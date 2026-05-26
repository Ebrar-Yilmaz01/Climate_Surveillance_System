"""
Application entrypoint for the Raspberry Pi runtime.

This module wires together all infrastructure adapters and services,
starts background tasks for synchronization and notifications, and
runs the main BLE discovery and measurement processing loop.
"""

from __future__ import annotations

import asyncio
import logging
from contextlib import suppress
from typing import Any

import uvicorn

from app.adapters.ble.ble_client import BleClimateClient
from app.adapters.ble.command_builder import CommandBuilder
from app.adapters.ble.scanner import scan_for_climate_station
from app.adapters.db.alert_state_repo import AlertStateRepository
from app.adapters.db.config_repo import ConfigRepository
from app.adapters.db.database import Database
from app.adapters.db.measurement_repo import MeasurementRepository
from app.adapters.db.occupancy_repo import OccupancyRepository
from app.adapters.db.sensor_station_assignment_repo import (
    SensorStationAssignmentRepository,
)
from app.adapters.db.threshold_repo import ThresholdRepository
from app.adapters.http.backend_client import BackendClient
from app.adapters.http.rpi_server import create_notify_app
from app.config.logging_config import configure_logging
from app.config.settings import load_settings
from app.domain.models import TransientMeasurementBuffer
from app.services.alerts.arduino_alert_service import ArduinoAlertService
from app.services.alerts.backend_alert_service import BackendAlertService
from app.services.arduino_hint_service import ArduinoHintService
from app.services.measurement_service import MeasurementService
from app.services.sync_service import SyncService
from app.services.thresholds.alert_factory import AlertFactory
from app.services.thresholds.threshold_evaluator import ThresholdEvaluator
from app.services.thresholds.threshold_service import ThresholdService

logger = logging.getLogger(__name__)

RuntimeState = dict[str, Any]


def _create_runtime_state() -> RuntimeState:
    """
    Creates the initial runtime state for the device process.

    The runtime state keeps track of relevant connectivity and startup
    conditions that are used for status reporting and recovery logic.

    :return: initial runtime state dictionary
    """
    return {
        "ble_connected": False,
        "backend_ok": True,
        "initial_config_loaded": False,
    }


def _compute_backoff_seconds(
    attempt: int,
    *,
    base_seconds: float,
    max_seconds: float,
) -> float:
    """
    Computes the exponential backoff delay for retry operations.

    The delay starts at the configured base value and doubles with each
    retry attempt until the configured maximum is reached.

    :param attempt: current retry attempt number
    :param base_seconds: initial retry delay in seconds
    :param max_seconds: upper bound for the retry delay
    :return: effective backoff delay in seconds
    """
    normalized_attempt = max(1, attempt)
    return min(max_seconds, base_seconds * (2 ** (normalized_attempt - 1)))


def _mark_backend_unavailable(runtime_state: RuntimeState) -> None:
    """
    Marks the backend as unavailable in the runtime state.

    A warning is logged only when the backend transitions from an
    available to an unavailable state.

    :param runtime_state: mutable runtime state dictionary
    """
    if runtime_state["backend_ok"]:
        logger.warning("Backend connectivity degraded")
    runtime_state["backend_ok"] = False


def _current_status(runtime_state: RuntimeState) -> str:
    """
    Determines the current device status for backend reporting.

    The device is considered online only if both the BLE connection and
    backend connectivity are currently available.

    :param runtime_state: current runtime state dictionary
    :return: status string for heartbeat reporting
    """
    return "ONLINE" if runtime_state["ble_connected"] and runtime_state["backend_ok"] else "DEGRADED"


async def _sync_initial_config_if_needed(
    sync_service: SyncService,
    raspberry_id: int,
    runtime_state: RuntimeState,
) -> None:
    """
    Triggers an initial configuration sync if no local config is available yet.

    If a configuration is already present, the method returns immediately.
    Otherwise, a full sync is requested and pending sync operations are executed.

    :param sync_service: synchronization service
    :param raspberry_id: raspberry pi identifier
    :param runtime_state: mutable runtime state dictionary
    """
    if runtime_state["initial_config_loaded"]:
        return

    logger.info("Attempting initial config sync for raspberry %s", raspberry_id)
    sync_service.request_full_sync()
    await sync_service.run_pending_syncs(raspberry_id)

    if sync_service.has_any_config():
        runtime_state["initial_config_loaded"] = True
        logger.info("Initial config sync completed for raspberry %s", raspberry_id)
    else:
        logger.warning(
            "Initial config sync finished without local config for raspberry %s",
            raspberry_id,
        )


async def _periodic_heartbeat(
    sync_service: SyncService,
    raspberry_id: int,
    interval_seconds: float,
    runtime_state: RuntimeState,
) -> None:
    """
    Periodically sends heartbeats and processes backend configuration updates.

    Each heartbeat reports the current device status and number of connected
    sensors. If configuration data becomes available, the runtime state is
    updated accordingly.

    :param sync_service: synchronization service
    :param raspberry_id: raspberry pi identifier
    :param interval_seconds: heartbeat interval in seconds
    :param runtime_state: mutable runtime state dictionary
    """
    while True:
        status = _current_status(runtime_state)
        connected_sensors = 1 if runtime_state["ble_connected"] else 0

        try:
            was_degraded = not runtime_state["backend_ok"]

            config_received = await sync_service.sync_config_via_heartbeat(
                raspberry_id=raspberry_id,
                status=status,
                connected_sensors=connected_sensors,
            )

            logger.debug(
                "Heartbeat processed raspberry_id=%s status=%s connected_sensors=%s config_received=%s",
                raspberry_id,
                status,
                connected_sensors,
                config_received,
            )

            runtime_state["backend_ok"] = True

            if config_received or sync_service.has_any_config():
                if not runtime_state["initial_config_loaded"]:
                    logger.info(
                        "Initial config is now available for raspberry %s",
                        raspberry_id,
                    )
                runtime_state["initial_config_loaded"] = True
            else:
                await _sync_initial_config_if_needed(
                    sync_service=sync_service,
                    raspberry_id=raspberry_id,
                    runtime_state=runtime_state,
                )

            if was_degraded:
                logger.info("Backend connectivity recovered")

        except Exception:
            logger.exception(
                "Heartbeat failed raspberry_id=%s status=%s",
                raspberry_id,
                status,
            )
            _mark_backend_unavailable(runtime_state)

        await asyncio.sleep(interval_seconds)


async def _periodic_measurement_upload(
    sync_service: SyncService,
    raspberry_id: int,
    interval_seconds: float,
    backoff_max_seconds: float,
) -> None:
    """
    Periodically uploads locally buffered measurements to the backend.

    On failure, the upload loop retries with exponential backoff up to the
    configured maximum delay.

    :param sync_service: synchronization service
    :param raspberry_id: raspberry pi identifier
    :param interval_seconds: regular upload interval in seconds
    :param backoff_max_seconds: maximum retry delay in seconds
    """
    failure_count = 0

    while True:
        try:
            await sync_service.upload_pending_measurements(raspberry_id)
            failure_count = 0
            await asyncio.sleep(interval_seconds)
        except Exception:
            failure_count += 1
            delay = _compute_backoff_seconds(
                failure_count,
                base_seconds=interval_seconds,
                max_seconds=backoff_max_seconds,
            )
            logger.exception(
                "Unexpected error during periodic measurement upload. Retrying in %.1f seconds.",
                delay,
            )
            await asyncio.sleep(delay)


async def _periodic_pending_syncs(
    sync_service: SyncService,
    raspberry_id: int,
    interval_seconds: float,
    backoff_max_seconds: float,
) -> None:
    """
    Periodically executes pending synchronization tasks.

    This includes deferred configuration-related synchronization and other
    queued backend interactions. Failed runs are retried with exponential
    backoff.

    :param sync_service: synchronization service
    :param raspberry_id: raspberry pi identifier
    :param interval_seconds: regular sync interval in seconds
    :param backoff_max_seconds: maximum retry delay in seconds
    """
    failure_count = 0

    while True:
        try:
            await sync_service.run_pending_syncs(raspberry_id)

            if sync_service.has_any_config():
                logger.debug(
                    "Pending sync run confirmed local config for raspberry %s",
                    raspberry_id,
                )

            failure_count = 0
            await asyncio.sleep(interval_seconds)
        except Exception:
            failure_count += 1
            delay = _compute_backoff_seconds(
                failure_count,
                base_seconds=interval_seconds,
                max_seconds=backoff_max_seconds,
            )
            logger.exception(
                "Unexpected error during periodic pending sync run. Retrying in %.1f seconds.",
                delay,
            )
            await asyncio.sleep(delay)


async def _run_notify_server(sync_service: SyncService, settings) -> None:
    """
    Runs the local HTTP notification server for backend-triggered updates.

    The server exposes endpoints that allow the backend to notify the
    Raspberry Pi about configuration changes or other synchronization events.

    :param sync_service: synchronization service used by the HTTP app
    :param settings: runtime settings object
    """
    app = create_notify_app(sync_service)

    config = uvicorn.Config(
        app=app,
        host=getattr(settings, "notify_host", "0.0.0.0"),
        port=getattr(settings, "notify_port", 8081),
        log_level=str(settings.log_level).lower(),
    )

    server = uvicorn.Server(config)
    await server.serve()


def _load_allowed_sensor_ids(
    sensor_station_assignment_repository: SensorStationAssignmentRepository,
    raspberry_pi_id: int,
) -> set[str]:
    """
    Loads the currently allowed sensor station IDs for the Raspberry Pi.

    Only active or assigned sensor stations with a non-empty identifier are
    considered valid.

    :param sensor_station_assignment_repository: repository for sensor assignments
    :param raspberry_pi_id: raspberry pi identifier
    :return: set of allowed sensor station IDs
    """
    assignments = sensor_station_assignment_repository.list_by_raspberry_id(raspberry_pi_id)

    allowed_ids = {
        str(assignment.sensor_station_id).strip()
        for assignment in assignments
        if assignment.sensor_station_id
        and str(assignment.sensor_station_id).strip()
        and (
            assignment.status is None
            or str(assignment.status).strip().upper() in {"ACTIVE", "ASSIGNED"}
        )
    }

    return allowed_ids


async def _wait_for_sensor_assignments(
    sensor_station_assignment_repository: SensorStationAssignmentRepository,
    raspberry_pi_id: int,
    poll_interval_seconds: float,
) -> set[str]:
    """
    Waits until at least one sensor station assignment is available.

    This method is used for idle mode when the Raspberry Pi currently has
    no assigned sensor stations to connect to.

    :param sensor_station_assignment_repository: repository for sensor assignments
    :param raspberry_pi_id: raspberry pi identifier
    :param poll_interval_seconds: polling interval in seconds
    :return: set of allowed sensor station IDs
    """
    logger.info(
        "Entering idle mode for raspberry %s. Waiting for sensor station assignments.",
        raspberry_pi_id,
    )

    while True:
        allowed_ids = _load_allowed_sensor_ids(
            sensor_station_assignment_repository=sensor_station_assignment_repository,
            raspberry_pi_id=raspberry_pi_id,
        )

        if allowed_ids:
            logger.info(
                "Leaving idle mode for raspberry %s. New sensor station assignments detected: %s",
                raspberry_pi_id,
                sorted(allowed_ids),
            )
            return allowed_ids

        logger.debug(
            "Idle mode active for raspberry %s. No sensor station assignments available yet.",
            raspberry_pi_id,
        )
        await asyncio.sleep(poll_interval_seconds)


async def run() -> None:
    """
    Starts and runs the Raspberry Pi application runtime.

    This method initializes configuration, database access, repositories,
    services, background tasks, and the BLE processing loop. It also
    handles reconnection and graceful cleanup on failures.

    :return: none
    """
    settings = load_settings()

    database = Database(settings.database_path)
    database.initialize()

    measurement_repository = MeasurementRepository(database)
    occupancy_repository = OccupancyRepository(database)
    threshold_repository = ThresholdRepository(database)
    alert_state_repository = AlertStateRepository(database)
    config_repository = ConfigRepository(database)
    sensor_station_assignment_repository = SensorStationAssignmentRepository(database)

    transient_measurement_buffer = TransientMeasurementBuffer(window_size=5)

    backend_client = BackendClient(
        base_url=settings.backend_base_url,
        device_id=settings.raspberry_pi_id,
        timeout_seconds=settings.backend_timeout_seconds,
    )

    backend_alert_service = BackendAlertService(backend_client)

    threshold_evaluator = ThresholdEvaluator()
    alert_factory = AlertFactory()

    threshold_service = ThresholdService(
        threshold_repository=threshold_repository,
        alert_state_repository=alert_state_repository,
        measurement_repository=measurement_repository,
        transient_measurement_buffer=transient_measurement_buffer,
        evaluator=threshold_evaluator,
        alert_factory=alert_factory,
        backend_alert_service=backend_alert_service,
    )

    runtime_state = _create_runtime_state()

    ble_client: BleClimateClient | None = None
    measurement_service: MeasurementService | None = None

    async def on_measurement(measurement) -> None:
        """
        Processes a received BLE measurement through the measurement service.

        :param measurement: received measurement payload
        """
        if measurement_service is None:
            raise RuntimeError("MeasurementService is not initialized")
        await measurement_service.handle_measurement(measurement)

    ble_client = BleClimateClient(
        settings=settings,
        on_measurement=on_measurement,
        room_id=settings.room_id,
        allowed_sensor_ids=set(),
    )

    warning_mapper = CommandBuilder()

    arduino_alert_service = ArduinoAlertService(
        ble_client=ble_client,
        mapper=warning_mapper,
        alert_state_repository=alert_state_repository,
    )

    arduino_hint_service = ArduinoHintService(
        ble_client=ble_client,
    )

    sync_service = SyncService(
        backend_client=backend_client,
        measurement_repository=measurement_repository,
        threshold_repository=threshold_repository,
        occupancy_repository=occupancy_repository,
        config_repository=config_repository,
        sensor_station_assignment_repository=sensor_station_assignment_repository,
        arduino_hint_service=arduino_hint_service,
    )

    measurement_service = MeasurementService(
        measurement_repository=measurement_repository,
        occupancy_repository=occupancy_repository,
        threshold_service=threshold_service,
        arduino_alert_service=arduino_alert_service,
        transient_measurement_buffer=transient_measurement_buffer,
    )

    measurement_service.initialize()

    notify_server_task = asyncio.create_task(_run_notify_server(sync_service, settings))
    hint_worker_task = asyncio.create_task(sync_service.hint_worker())
    heartbeat_task = asyncio.create_task(
        _periodic_heartbeat(
            sync_service=sync_service,
            raspberry_id=settings.raspberry_pi_id,
            interval_seconds=settings.heartbeat_interval_seconds,
            runtime_state=runtime_state,
        )
    )

    try:
        ble_retry_attempt = 0

        while True:
            measurement_upload_task: asyncio.Task | None = None
            pending_sync_task: asyncio.Task | None = None

            try:
                allowed_ids = _load_allowed_sensor_ids(
                    sensor_station_assignment_repository=sensor_station_assignment_repository,
                    raspberry_pi_id=settings.raspberry_pi_id,
                )

                ble_client.allowed_sensor_ids = allowed_ids

                if not allowed_ids:
                    runtime_state["ble_connected"] = False
                    ble_retry_attempt = 0
                    ble_client.allowed_sensor_ids = set()

                    allowed_ids = await _wait_for_sensor_assignments(
                        sensor_station_assignment_repository=sensor_station_assignment_repository,
                        raspberry_pi_id=settings.raspberry_pi_id,
                        poll_interval_seconds=settings.pending_sync_interval_seconds,
                    )

                    ble_client.allowed_sensor_ids = allowed_ids

                logger.info(
                    "Allowed sensor station IDs for raspberry %s: %s",
                    settings.raspberry_pi_id,
                    sorted(allowed_ids),
                )

                device = await scan_for_climate_station(
                    settings=settings,
                    allowed_sensor_ids=allowed_ids,
                    logger=logger,
                )

                if device is None:
                    ble_retry_attempt += 1
                    delay = _compute_backoff_seconds(
                        ble_retry_attempt,
                        base_seconds=settings.ble_scan_retry_delay_seconds,
                        max_seconds=settings.ble_scan_retry_max_seconds,
                    )
                    logger.info(
                        "No allowed sensor found. Retrying in %.1f seconds.",
                        delay,
                    )
                    await asyncio.sleep(delay)
                    continue

                advertised_sensor_id = (device.name or "").strip()
                if not advertised_sensor_id:
                    ble_retry_attempt += 1
                    delay = _compute_backoff_seconds(
                        ble_retry_attempt,
                        base_seconds=settings.ble_scan_retry_delay_seconds,
                        max_seconds=settings.ble_scan_retry_max_seconds,
                    )
                    logger.warning(
                        "Discovered BLE device without advertised sensor ID. Retrying in %.1f seconds.",
                        delay,
                    )
                    await asyncio.sleep(delay)
                    continue

                connected_device = await ble_client.connect(
                    ble_device=device,
                    sensor_id=advertised_sensor_id,
                )

                runtime_state["ble_connected"] = True
                ble_retry_attempt = 0

                await ble_client.start_measurement_notifications()

                logger.info(
                    "BLE pipeline is running for sensor %s (%s)",
                    connected_device.sensor_id,
                    connected_device.address,
                )

                # Start periodic background tasks only while a BLE device is connected.
                measurement_upload_task = asyncio.create_task(
                    _periodic_measurement_upload(
                        sync_service=sync_service,
                        raspberry_id=settings.raspberry_pi_id,
                        interval_seconds=settings.server_upload_interval_seconds,
                        backoff_max_seconds=settings.backend_retry_max_seconds,
                    )
                )

                pending_sync_task = asyncio.create_task(
                    _periodic_pending_syncs(
                        sync_service=sync_service,
                        raspberry_id=settings.raspberry_pi_id,
                        interval_seconds=settings.pending_sync_interval_seconds,
                        backoff_max_seconds=settings.backend_retry_max_seconds,
                    )
                )

                # Keep the loop alive as long as the BLE connection remains active.
                while ble_client.client is not None and ble_client.client.is_connected:
                    await asyncio.sleep(1)

                runtime_state["ble_connected"] = False
                logger.warning("BLE connection lost. Restarting discovery loop.")

            except Exception:
                runtime_state["ble_connected"] = False
                ble_retry_attempt += 1
                delay = _compute_backoff_seconds(
                    ble_retry_attempt,
                    base_seconds=settings.ble_scan_retry_delay_seconds,
                    max_seconds=settings.ble_scan_retry_max_seconds,
                )
                logger.exception(
                    "Unexpected error in BLE main loop. Retrying in %.1f seconds.",
                    delay,
                )
                await asyncio.sleep(delay)
            finally:
                for task in (measurement_upload_task, pending_sync_task):
                    if task is not None:
                        task.cancel()
                        with suppress(asyncio.CancelledError):
                            await task

                if ble_client is not None:
                    with suppress(Exception):
                        await ble_client.disconnect()

                runtime_state["ble_connected"] = False

    finally:
        for task in (notify_server_task, hint_worker_task, heartbeat_task):
            task.cancel()

        for task in (notify_server_task, hint_worker_task, heartbeat_task):
            with suppress(asyncio.CancelledError):
                await task


def main() -> None:
    """
    Starts the Raspberry Pi application from the command line.

    This method loads settings, configures logging, and executes the
    asynchronous runtime until shutdown.

    :return: none
    """
    settings = load_settings()
    configure_logging(settings.log_level, settings.log_file_path)
    try:
        asyncio.run(run())
    except KeyboardInterrupt:
        logger.info("Shutdown requested by user")


if __name__ == "__main__":
    main()