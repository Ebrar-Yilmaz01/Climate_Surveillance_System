from __future__ import annotations

import asyncio
import logging
from contextlib import suppress

import uvicorn

from main.rpi.app.adapters.ble.command_builder import CommandBuilder
from app.adapters.ble.scanner import scan_for_climate_station
from main.rpi.app.adapters.ble.ble_client import BleClimateClient
from app.adapters.db.alert_state_repo import AlertStateRepository
from app.adapters.db.config_repo import ConfigRepository
from app.adapters.db.measurement_repo import MeasurementRepository
from app.adapters.db.occupancy_repo import OccupancyRepository
from app.adapters.db.sensor_station_assignment_repo import SensorStationAssignmentRepository
from app.adapters.db.threshold_repo import ThresholdRepository
from app.adapters.http.backend_client import BackendClient
from app.config.settings import load_settings
from app.domain.models import TransientMeasurementBuffer
from app.services.measurement_service import MeasurementService
from main.rpi.app.services.alerts.arduino_alert_service import ArduinoAlertService
from main.rpi.app.services.alerts.backend_alert_service import BackendAlertService
from main.rpi.app.services.arduino_hint_service import ArduinoHintService
from main.rpi.app.adapters.http.rpi_server import create_notify_app
from main.rpi.app.services.sync_service import SyncService
from app.services.thresholds.alert_factory import AlertFactory
from app.services.thresholds.threshold_evaluator import ThresholdEvaluator
from app.services.thresholds.threshold_service import ThresholdService

logger = logging.getLogger(__name__)


def configure_logging(log_level: str) -> None:
    logging.basicConfig(
        level=log_level,
        format="%(asctime)s | %(levelname)s | %(name)s | %(message)s",
    )


async def _periodic_measurement_upload(
    sync_service: SyncService,
    raspberry_id: str,
    interval_seconds: float,
) -> None:
    while True:
        try:
            await sync_service.upload_pending_measurements(raspberry_id)
        except Exception:
            logger.exception("Unexpected error during periodic measurement upload")

        await asyncio.sleep(interval_seconds)


async def _periodic_pending_syncs(
    sync_service: SyncService,
    raspberry_id: str,
    interval_seconds: float,
) -> None:
    while True:
        try:
            await sync_service.run_pending_syncs(raspberry_id)
        except Exception:
            logger.exception("Unexpected error during periodic pending sync run")

        await asyncio.sleep(interval_seconds)


async def _run_notify_server(sync_service: SyncService, settings) -> None:
    app = create_notify_app(sync_service)

    config = uvicorn.Config(
        app=app,
        host=getattr(settings, "notify_host", "0.0.0.0"),
        port=getattr(settings, "notify_port", 8081),
        log_level=str(settings.log_level).lower(),
    )
    server = uvicorn.Server(config)
    await server.serve()


async def run() -> None:
    settings = load_settings()

    measurement_repository = MeasurementRepository(settings.database_path)
    occupancy_repository = OccupancyRepository(settings.database_path)
    threshold_repository = ThresholdRepository(settings.database_path)
    alert_state_repository = AlertStateRepository(settings.database_path)
    config_repository = ConfigRepository(settings.database_path)
    sensor_station_assignment_repository = SensorStationAssignmentRepository(
        settings.database_path
    )

    transient_measurement_buffer = TransientMeasurementBuffer(window_size=5)

    backend_client = BackendClient(
        base_url=settings.backend_base_url,
        device_id=settings.raspberry_pi_id,
        timeout_seconds=getattr(settings, "backend_timeout_seconds", 10.0),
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

    ble_client: BleClimateClient | None = None
    measurement_service: MeasurementService | None = None

    async def on_measurement(measurement) -> None:
        if measurement_service is None:
            raise RuntimeError("MeasurementService is not initialized")
        await measurement_service.handle_measurement(measurement)

    ble_client = BleClimateClient(
        settings=settings,
        on_measurement=on_measurement,
        room_id=settings.room_id,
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

    try:
        while True:
            device = await scan_for_climate_station(settings, logger=logger)
            if device is None:
                logger.info(
                    "No matching sensor found. Retrying in %s seconds.",
                    settings.scan_retry_delay_seconds,
                )
                await asyncio.sleep(settings.scan_retry_delay_seconds)
                continue

            measurement_upload_task: asyncio.Task | None = None
            pending_sync_task: asyncio.Task | None = None

            try:
                connected_device = await ble_client.connect(device)
                await ble_client.start_measurement_notifications()

                logger.info(
                    "BLE pipeline is running for sensor %s (%s)",
                    connected_device.sensor_id,
                    connected_device.address,
                )

                measurement_upload_task = asyncio.create_task(
                    _periodic_measurement_upload(
                        sync_service=sync_service,
                        raspberry_id=settings.raspberry_pi_id,
                        interval_seconds=getattr(
                            settings,
                            "measurement_upload_interval_seconds",
                            30.0,
                        ),
                    )
                )

                pending_sync_task = asyncio.create_task(
                    _periodic_pending_syncs(
                        sync_service=sync_service,
                        raspberry_id=settings.raspberry_pi_id,
                        interval_seconds=getattr(
                            settings,
                            "pending_sync_interval_seconds",
                            5.0,
                        ),
                    )
                )

                while ble_client.client is not None and ble_client.client.is_connected:
                    await asyncio.sleep(1)

                logger.warning("BLE connection lost. Restarting discovery loop.")
            except Exception:
                logger.exception("Unexpected error in BLE main loop")
            finally:
                for task in (measurement_upload_task, pending_sync_task):
                    if task is not None:
                        task.cancel()
                        with suppress(asyncio.CancelledError):
                            await task

                if ble_client is not None:
                    with suppress(Exception):
                        await ble_client.disconnect()

                await asyncio.sleep(settings.scan_retry_delay_seconds)
    finally:
        notify_server_task.cancel()
        hint_worker_task.cancel()

        with suppress(asyncio.CancelledError):
            await notify_server_task
        with suppress(asyncio.CancelledError):
            await hint_worker_task

def main() -> None:
    settings = load_settings()
    configure_logging(settings.log_level)
    asyncio.run(run())


if __name__ == "__main__":
    main()