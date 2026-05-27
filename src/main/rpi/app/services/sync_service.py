"""
Synchronization service for backend communication and local config updates.

This module coordinates measurement uploads, configuration synchronization,
occupancy and threshold refreshes, and forwarding of hint messages to the
Arduino side of the system.
"""

from __future__ import annotations

import asyncio
import logging
from dataclasses import dataclass, fields
from typing import Any

import requests

from app.adapters.db.config_repo import ConfigRepository
from app.adapters.db.measurement_repo import MeasurementRepository
from app.adapters.db.occupancy_repo import OccupancyRepository
from app.adapters.db.sensor_station_assignment_repo import (
    SensorStationAssignmentRepository,
)
from app.adapters.db.threshold_repo import ThresholdRepository
from app.adapters.http.backend_client import BackendClient, BackendUnavailableError
from app.adapters.http.mappers.config_mapper import ConfigMapper
from app.adapters.http.mappers.measurement_mapper import MeasurementMapper
from app.adapters.http.mappers.occupancy_mapper import OccupancyMapper
from app.adapters.http.mappers.sensor_station_assignment_mapper import (
    SensorStationAssignmentMapper,
)
from app.adapters.http.mappers.threshold_mapper import ThresholdMapper
from app.domain.models import HintMessage, RaspberryConfig

from .arduino_hint_service import ArduinoHintService

logger = logging.getLogger(__name__)


@dataclass(slots=True)
class PendingUpdates:
    """
    Tracks which backend synchronization steps are currently pending.

    Each flag represents a specific data area that should be refreshed
    from the backend during the next pending sync run.
    """

    thresholds: bool = False
    occupancy: bool = False
    config: bool = False
    sensor_station_assignments: bool = False
    full_sync: bool = False


class SyncService:
    """
    Service for synchronizing local Raspberry Pi state with the backend.

    This service uploads pending measurements, fetches backend-managed
    configuration data, stores synchronized state locally, and forwards
    queued hint messages to the Arduino communication service.
    """

    def __init__(
        self,
        backend_client: BackendClient,
        measurement_repository: MeasurementRepository,
        threshold_repository: ThresholdRepository,
        occupancy_repository: OccupancyRepository,
        config_repository: ConfigRepository,
        sensor_station_assignment_repository: SensorStationAssignmentRepository,
        arduino_hint_service: ArduinoHintService,
    ) -> None:
        """
        Creates a new synchronization service instance.

        :param backend_client: HTTP client for backend communication
        :param measurement_repository: repository for locally buffered measurements
        :param threshold_repository: repository for threshold data
        :param occupancy_repository: repository for occupancy data
        :param config_repository: repository for Raspberry Pi configuration
        :param sensor_station_assignment_repository: repository for sensor station assignments
        :param arduino_hint_service: service for forwarding hints to Arduino devices
        """
        self.backend_client = backend_client
        self.measurement_repository = measurement_repository
        self.threshold_repository = threshold_repository
        self.occupancy_repository = occupancy_repository
        self.config_repository = config_repository
        self.sensor_station_assignment_repository = sensor_station_assignment_repository
        self.arduino_hint_service = arduino_hint_service
        self.pending_updates = PendingUpdates()
        self.hint_queue: asyncio.Queue[HintMessage] = asyncio.Queue()
        self.backend_reachable = True

    @staticmethod
    def _is_backend_unreachable_error(exc: Exception) -> bool:
        return isinstance(
            exc,
            (
                BackendUnavailableError,
                requests.exceptions.ConnectTimeout,
                requests.exceptions.ReadTimeout,
                requests.exceptions.ConnectionError,
                requests.exceptions.Timeout,
            ),
        )

    def _mark_backend_unreachable(self) -> None:
        self.backend_reachable = False

    def _mark_backend_reachable(self) -> None:
        self.backend_reachable = True

    async def upload_pending_measurements(self, raspberry_id: int) -> int:
        """
        Uploads locally buffered measurements to the backend.

        Invalid measurements are removed locally before upload. Successfully
        uploaded measurements are marked as uploaded in the local repository.

        :param raspberry_id: raspberry pi identifier
        :return: number of successfully uploaded measurements
        """
        pending = self.measurement_repository.get_pending_measurements(limit=100)
        pending_count = self.measurement_repository.count_pending_measurements()

        if not pending:
            logger.debug(
                "No pending measurements to upload for raspberry=%s pending_count=%s",
                raspberry_id,
                pending_count,
            )
            return 0

        valid_pairs: list[tuple[int, Any]] = []
        skipped_count = 0

        for measurement_id, measurement in pending:
            try:
                dto = MeasurementMapper.to_dto(measurement_id, measurement)
            except (TypeError, ValueError):
                logger.warning(
                    "Deleting invalid pending measurement id=%s room_id=%r sensor_id=%r for raspberry=%s",
                    measurement_id,
                    getattr(measurement, "room_id", None),
                    getattr(measurement, "sensor_id", None),
                    raspberry_id,
                    exc_info=True,
                )
                self.measurement_repository.delete_measurement(measurement_id)
                skipped_count += 1
                continue

            valid_pairs.append((measurement_id, dto))

        if not valid_pairs:
            logger.warning(
                "No valid pending measurements to upload for raspberry=%s pending_total=%s deleted_invalid=%s",
                raspberry_id,
                pending_count,
                skipped_count,
            )
            return 0

        measurement_ids = [measurement_id for measurement_id, _ in valid_pairs]
        measurement_dtos = [dto for _, dto in valid_pairs]

        logger.info(
            "Starting upload of %s valid pending measurements for raspberry=%s pending_total=%s deleted_invalid=%s",
            len(measurement_dtos),
            raspberry_id,
            pending_count,
            skipped_count,
        )

        try:
            uploaded_ids = await self.backend_client.upload_measurements(
                raspberry_id=raspberry_id,
                measurements=measurement_dtos,
            )
            self._mark_backend_reachable()
        except BackendUnavailableError as exc:
            self._mark_backend_unreachable()
            logger.warning(
                "Backend unavailable while uploading pending measurements for raspberry=%s; keeping measurements buffered locally. details=%s",
                raspberry_id,
                exc,
            )
            return 0
        except Exception as exc:
            if isinstance(exc, requests.exceptions.HTTPError):
                logger.exception(
                    "Backend rejected pending measurement upload for raspberry=%s",
                    raspberry_id,
                )
                return 0
            logger.exception(
                "Unexpected error while uploading pending measurements for raspberry=%s",
                raspberry_id,
            )
            return 0

        if not uploaded_ids:
            logger.warning(
                "Backend returned no uploaded ids for raspberry=%s after sending %s measurements",
                raspberry_id,
                len(measurement_dtos),
            )
            return 0

        uploaded_id_set = set(uploaded_ids)
        known_uploaded_ids = [
            measurement_id
            for measurement_id in measurement_ids
            if measurement_id in uploaded_id_set
        ]

        if not known_uploaded_ids:
            logger.warning(
                "Backend returned uploaded ids not matching local pending ids for raspberry=%s returned_ids=%s",
                raspberry_id,
                uploaded_ids,
            )
            return 0

        self.measurement_repository.mark_measurements_uploaded(known_uploaded_ids)

        remaining_count = self.measurement_repository.count_pending_measurements()
        logger.info(
            "Uploaded %s of %s valid pending measurements for raspberry=%s remaining_pending=%s deleted_invalid=%s",
            len(known_uploaded_ids),
            len(measurement_dtos),
            raspberry_id,
            remaining_count,
            skipped_count,
        )

        if len(known_uploaded_ids) < len(measurement_dtos):
            logger.warning(
                "Partial measurement upload for raspberry=%s uploaded=%s batch_size=%s remaining_pending=%s",
                raspberry_id,
                len(known_uploaded_ids),
                len(measurement_dtos),
                remaining_count,
            )

        return len(known_uploaded_ids)

    async def sync_thresholds(self, raspberry_id: int) -> None:
        """
        Synchronizes threshold data from the backend.

        Downloaded threshold DTOs are mapped to local models and replace the
        current locally stored threshold state.

        :param raspberry_id: raspberry pi identifier
        """
        logger.info("Starting threshold sync for raspberry=%s", raspberry_id)
        try:
            threshold_dtos = await self.backend_client.fetch_thresholds(raspberry_id)
            self._mark_backend_reachable()
            thresholds = [ThresholdMapper.from_dto(dto) for dto in threshold_dtos]
            self.threshold_repository.replace_all(thresholds)
            self.pending_updates.thresholds = False
            logger.info(
                "Threshold sync completed for raspberry=%s with %s entries",
                raspberry_id,
                len(thresholds),
            )
        except BackendUnavailableError as exc:
            self._mark_backend_unreachable()
            logger.warning(
                "Threshold sync skipped because backend is unreachable for raspberry=%s. details=%s",
                raspberry_id,
                exc,
            )
            return
        except Exception as exc:
            if isinstance(exc, requests.exceptions.HTTPError):
                logger.exception(
                    "Threshold sync failed with backend HTTP error for raspberry=%s",
                    raspberry_id,
                )
                return
            logger.exception("Threshold sync failed for raspberry=%s", raspberry_id)

    async def sync_occupancy(self, raspberry_id: int) -> None:
        """
        Synchronizes occupancy data from the backend.

        Downloaded occupancy DTOs are mapped to local models and replace the
        current locally stored occupancy state.

        :param raspberry_id: raspberry pi identifier
        """
        logger.info("Starting occupancy sync for raspberry=%s", raspberry_id)
        try:
            occupancy_dtos = await self.backend_client.fetch_occupancies(raspberry_id)
            self._mark_backend_reachable()
            occupancies = [OccupancyMapper.from_dto(dto) for dto in occupancy_dtos]
            self.occupancy_repository.replace_all(occupancies)
            self.pending_updates.occupancy = False
            logger.info(
                "Occupancy sync completed for raspberry=%s with %s entries",
                raspberry_id,
                len(occupancies),
            )
        except BackendUnavailableError as exc:
            self._mark_backend_unreachable()
            logger.warning(
                "Occupancy sync skipped because backend is unreachable for raspberry=%s. details=%s",
                raspberry_id,
                exc,
            )
            return
        except Exception as exc:
            if isinstance(exc, requests.exceptions.HTTPError):
                logger.exception(
                    "Occupancy sync failed with backend HTTP error for raspberry=%s",
                    raspberry_id,
                )
                return
            logger.exception("Occupancy sync failed for raspberry=%s", raspberry_id)

    async def sync_sensor_station_assignments(self, raspberry_id: int) -> None:
        """
        Synchronizes sensor station assignments from the backend.

        Downloaded assignment DTOs are mapped to local models and stored in
        the local assignment repository.

        :param raspberry_id: raspberry pi identifier
        """
        logger.info("Starting sensor station assignment sync for raspberry=%s", raspberry_id)
        try:
            assignment_dtos = await self.backend_client.fetch_sensor_station_assignments(
                raspberry_id
            )
            self._mark_backend_reachable()
            assignments = [
                SensorStationAssignmentMapper.from_dto(dto)
                for dto in assignment_dtos
            ]
            self.sensor_station_assignment_repository.save_all(assignments)
            self.pending_updates.sensor_station_assignments = False
            logger.info(
                "Sensor station assignment sync completed for raspberry=%s with %s entries",
                raspberry_id,
                len(assignments),
            )
        except BackendUnavailableError as exc:
            self._mark_backend_unreachable()
            logger.warning(
                "Sensor station assignment sync skipped because backend is unreachable for raspberry=%s. details=%s",
                raspberry_id,
                exc,
            )
            return
        except Exception as exc:
            if isinstance(exc, requests.exceptions.HTTPError):
                logger.exception(
                    "Sensor station assignment sync failed with backend HTTP error for raspberry=%s",
                    raspberry_id,
                )
                return
            logger.exception(
                "Sensor station assignment sync failed for raspberry=%s",
                raspberry_id,
            )

    async def sync_config(self, raspberry_id: int) -> None:
        """
        Synchronizes the full Raspberry Pi configuration from the backend.

        The received configuration is mapped and stored locally together with
        its nested configuration elements.

        :param raspberry_id: raspberry pi identifier
        """
        logger.info("Starting config sync for raspberry=%s", raspberry_id)
        try:
            config_dto = await self.backend_client.fetch_config(raspberry_id)
            self._mark_backend_reachable()
            config = ConfigMapper.from_dto(config_dto)
            await self.save_full_config(config)
            self.pending_updates.config = False
            logger.info("Config sync completed for raspberry=%s", raspberry_id)
        except BackendUnavailableError as exc:
            self._mark_backend_unreachable()
            logger.warning(
                "Config sync skipped because backend is unreachable for raspberry=%s. details=%s",
                raspberry_id,
                exc,
            )
            return
        except Exception as exc:
            if isinstance(exc, requests.exceptions.HTTPError):
                logger.exception(
                    "Config sync failed with backend HTTP error for raspberry=%s",
                    raspberry_id,
                )
                return
            logger.exception("Config sync failed for raspberry=%s", raspberry_id)

    async def sync_config_via_heartbeat(
        self,
        raspberry_id: int,
        status: str = "ONLINE",
        connected_sensors: int | None = None,
    ) -> bool:
        """
        Sends a heartbeat and optionally receives updated configuration data.

        If the backend includes configuration data in the heartbeat response,
        the full config is stored locally and all pending sync flags are cleared.

        :param raspberry_id: raspberry pi identifier
        :param status: current runtime status of the device
        :param connected_sensors: number of currently connected sensors
        :return: true if configuration data was received, otherwise false
        """
        logger.info(
            "Starting heartbeat config sync for raspberry=%s status=%s connected_sensors=%s",
            raspberry_id,
            status,
            connected_sensors,
        )

        try:
            config_dto = await self.backend_client.send_heartbeat(
                raspberry_id=raspberry_id,
                status=status,
                connected_sensors=connected_sensors,
            )
            self._mark_backend_reachable()
        except BackendUnavailableError as exc:
            self._mark_backend_unreachable()
            logger.warning(
                "Heartbeat skipped because backend is unreachable for raspberry=%s; continuing with local state. details=%s",
                raspberry_id,
                exc,
            )
            self.pending_updates.config = True
            self.pending_updates.thresholds = True
            self.pending_updates.occupancy = True
            self.pending_updates.sensor_station_assignments = True
            return False
        except Exception as exc:
            if isinstance(exc, requests.exceptions.HTTPError):
                logger.exception(
                    "Heartbeat failed with backend HTTP error for raspberry=%s",
                    raspberry_id,
                )
                self.pending_updates.config = True
                return False
            logger.exception(
                "Heartbeat config sync failed unexpectedly for raspberry=%s",
                raspberry_id,
            )
            self.pending_updates.config = True
            return False

        if config_dto is None:
            logger.debug("Heartbeat returned no config for raspberry=%s", raspberry_id)
            return False

        config = ConfigMapper.from_dto(config_dto)
        await self.save_full_config(config)

        self.pending_updates.config = False
        self.pending_updates.thresholds = False
        self.pending_updates.occupancy = False
        self.pending_updates.sensor_station_assignments = False
        self.pending_updates.full_sync = False

        logger.info(
            "Heartbeat config details: config_room=%s threshold_room=%s occupancy_room=%s thresholds_present=%s occupancy_present=%s",
            config.room_id,
            getattr(config.thresholds, "room_id", None),
            getattr(config.occupancy, "room_id", None),
            config.thresholds is not None,
            config.occupancy is not None,
        )
        return True

    async def save_full_config(self, config: RaspberryConfig) -> None:
        """
        Persists a full Raspberry Pi configuration locally.

        The main configuration is stored first. Nested threshold, occupancy,
        and sensor station assignment data are stored if present.

        :param config: full Raspberry Pi configuration model
        """
        logger.info("Saving full Raspberry config for room_id=%s", config.room_id)

        self.config_repository.save(config)

        thresholds = getattr(config, "thresholds", None)
        if thresholds is not None:
            self.threshold_repository.save(thresholds)
            logger.info("Saved thresholds for room_id=%s", thresholds.room_id)

        occupancy = getattr(config, "occupancy", None)
        if occupancy is not None:
            self.occupancy_repository.save(occupancy)
            logger.info("Saved occupancy for room_id=%s", occupancy.room_id)

        assignments = getattr(config, "sensor_stations", None)
        if assignments is not None:
            self.sensor_station_assignment_repository.replace_for_room(
                config.room_id,
                assignments,
            )

        logger.info("Saved full Raspberry config for room_id=%s", config.room_id)

    async def run_pending_syncs(self, raspberry_id: int) -> None:
        """
        Executes all currently requested synchronization steps.

        Synchronization actions are selected based on the pending update flags.
        A full sync triggers all individual sync operations.

        :param raspberry_id: raspberry pi identifier
        """
        if not any(
            getattr(self.pending_updates, f.name)
            for f in fields(self.pending_updates)
        ):
            logger.debug("No pending sync requests for raspberry=%s", raspberry_id)
            return

        if not self.backend_reachable:
            logger.info(
                "Skipping pending syncs for raspberry=%s because backend is currently unreachable flags=%s",
                raspberry_id,
                self.pending_updates,
            )
            return

        logger.info(
            "Running pending syncs for raspberry=%s flags=%s",
            raspberry_id,
            self.pending_updates,
        )

        if self.pending_updates.full_sync or self.pending_updates.config:
            await self.sync_config(raspberry_id)
            if not self.backend_reachable:
                logger.info(
                    "Stopping pending sync run early for raspberry=%s because backend became unreachable during config sync",
                    raspberry_id,
                )
                return

        if self.pending_updates.full_sync or self.pending_updates.thresholds:
            await self.sync_thresholds(raspberry_id)
            if not self.backend_reachable:
                logger.info(
                    "Stopping pending sync run early for raspberry=%s because backend became unreachable during threshold sync",
                    raspberry_id,
                )
                return

        if self.pending_updates.full_sync or self.pending_updates.occupancy:
            await self.sync_occupancy(raspberry_id)
            if not self.backend_reachable:
                logger.info(
                    "Stopping pending sync run early for raspberry=%s because backend became unreachable during occupancy sync",
                    raspberry_id,
                )
                return

        if (
            self.pending_updates.full_sync
            or self.pending_updates.sensor_station_assignments
        ):
            await self.sync_sensor_station_assignments(raspberry_id)
            if not self.backend_reachable:
                logger.info(
                    "Stopping pending sync run early for raspberry=%s because backend became unreachable during sensor station assignment sync",
                    raspberry_id,
                )
                return

        self.pending_updates.full_sync = False
        logger.info("Finished pending sync run for raspberry=%s", raspberry_id)

    async def enqueue_hint(self, hint: HintMessage) -> None:
        """
        Queues a hint message for asynchronous Arduino delivery.

        :param hint: hint message to forward
        """
        await self.hint_queue.put(hint)
        logger.info(
            "Queued hint for Arduino room=%s queue_size=%s",
            getattr(hint, "room_id", None),
            self.hint_queue.qsize(),
        )

    async def hint_worker(self) -> None:
        """
        Processes queued hint messages and forwards them to Arduino devices.

        The worker runs continuously and marks each queue item as completed
        after processing, regardless of success or failure.
        """
        while True:
            hint = await self.hint_queue.get()
            try:
                logger.info(
                    "Forwarding hint to Arduino room=%s",
                    getattr(hint, "room_id", None),
                )
                await self.arduino_hint_service.send_hint(hint)
                logger.info(
                    "Successfully forwarded hint to Arduino room=%s",
                    getattr(hint, "room_id", None),
                )
            except Exception:
                logger.exception("Failed to forward hint to Arduino")
            finally:
                self.hint_queue.task_done()

    def has_any_config(self) -> bool:
        """
        Checks whether a local Raspberry Pi configuration is currently available.

        :return: true if a local config exists, otherwise false
        """
        getter = getattr(self.config_repository, "get", None)
        if callable(getter):
            try:
                return getter() is not None
            except Exception:
                logger.debug("Config repository get() failed", exc_info=True)
                return False

        logger.debug("Config repository has no get() method")
        return False

    def request_threshold_sync(self) -> None:
        """
        Marks threshold synchronization as pending.
        """
        self.pending_updates.thresholds = True
        logger.info("Threshold sync requested")

    def request_occupancy_sync(self) -> None:
        """
        Marks occupancy synchronization as pending.
        """
        self.pending_updates.occupancy = True
        logger.info("Occupancy sync requested")

    def request_config_sync(self) -> None:
        """
        Marks configuration synchronization as pending.
        """
        self.pending_updates.config = True
        logger.info("Config sync requested")

    def request_sensor_station_assignment_sync(self) -> None:
        """
        Marks sensor station assignment synchronization as pending.
        """
        self.pending_updates.sensor_station_assignments = True
        logger.info("Sensor station assignment sync requested")

    def request_full_sync(self) -> None:
        """
        Marks a full synchronization run as pending.
        """
        self.pending_updates.full_sync = True
        logger.info("Full sync requested")