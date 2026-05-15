from __future__ import annotations

import asyncio
import logging
from dataclasses import dataclass

from app.adapters.db.config_repo import ConfigRepository
from app.adapters.db.measurement_repo import MeasurementRepository
from app.adapters.db.occupancy_repo import OccupancyRepository
from app.adapters.db.sensor_station_assignment_repo import (
    SensorStationAssignmentRepository,
)
from app.adapters.db.threshold_repo import ThresholdRepository
from app.adapters.http.backend_client import BackendClient
from app.adapters.http.mappers.config_mapper import ConfigMapper
from app.adapters.http.mappers.occupancy_mapper import OccupancyMapper
from app.adapters.http.mappers.measurement_mapper import MeasurementMapper
from app.adapters.http.mappers.sensor_station_assignment_mapper import (
    SensorStationAssignmentMapper,
)
from app.adapters.http.mappers.threshold_mapper import ThresholdMapper
from app.domain.models import HintMessage, RaspberryConfig
from .arduino_hint_service import ArduinoHintService

logger = logging.getLogger(__name__)


@dataclass(slots=True)
class PendingUpdates:
    thresholds: bool = False
    occupancy: bool = False
    config: bool = False
    sensor_station_assignments: bool = False
    full_sync: bool = False


class SyncService:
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
        self.backend_client = backend_client
        self.measurement_repository = measurement_repository
        self.threshold_repository = threshold_repository
        self.occupancy_repository = occupancy_repository
        self.config_repository = config_repository
        self.sensor_station_assignment_repository = sensor_station_assignment_repository
        self.arduino_hint_service = arduino_hint_service
        self.pending_updates = PendingUpdates()
        self.hint_queue: asyncio.Queue[HintMessage] = asyncio.Queue()

    async def upload_pending_measurements(self, raspberry_id: str) -> int:
        measurements = self.measurement_repository.get_unsynced_measurements()
        if not measurements:
            return 0

        measurement_dtos = [MeasurementMapper.to_dto(m) for m in measurements]

        try:
            uploaded_ids = await self.backend_client.upload_measurements(
                raspberry_id=raspberry_id,
                measurements=measurement_dtos,
            )
        except Exception:
            logger.exception("Failed to upload pending measurements")
            return 0

        if uploaded_ids:
            self.measurement_repository.mark_as_synced(uploaded_ids)

        logger.info("Uploaded %s measurements", len(uploaded_ids))
        return len(uploaded_ids)

    async def sync_thresholds(self, raspberry_id: str) -> None:
        try:
            threshold_dtos = await self.backend_client.fetch_thresholds(raspberry_id)
            thresholds = [ThresholdMapper.from_dto(dto) for dto in threshold_dtos]
            self.threshold_repository.replace_all(thresholds)
            self.pending_updates.thresholds = False
            logger.info("Threshold sync completed with %s entries", len(thresholds))
        except Exception:
            logger.exception("Threshold sync failed")

    async def sync_occupancy(self, raspberry_id: str) -> None:
        try:
            occupancy_dtos = await self.backend_client.fetch_occupancies(raspberry_id)
            occupancies = [OccupancyMapper.from_dto(dto) for dto in occupancy_dtos]
            self.occupancy_repository.replace_all(occupancies)
            self.pending_updates.occupancy = False
            logger.info("Occupancy sync completed with %s entries", len(occupancies))
        except Exception:
            logger.exception("Occupancy sync failed")

    async def sync_sensor_station_assignments(self, raspberry_id: str) -> None:
        try:
            assignment_dtos = await self.backend_client.fetch_sensor_station_assignments(
                raspberry_id
            )
            assignments = [
                SensorStationAssignmentMapper.from_dto(dto)
                for dto in assignment_dtos
            ]
            self.sensor_station_assignment_repository.save_all(assignments)
            self.pending_updates.sensor_station_assignments = False
            logger.info(
                "Sensor station assignment sync completed with %s entries",
                len(assignments),
            )
        except Exception:
            logger.exception("Sensor station assignment sync failed")

    async def sync_config(self, raspberry_id: str) -> None:
        try:
            config_dto = await self.backend_client.fetch_config(raspberry_id)
            config = ConfigMapper.from_dto(config_dto)
            await self.save_full_config(config)
            self.pending_updates.config = False
            logger.info("Config sync completed")
        except Exception:
            logger.exception("Config sync failed")

    async def save_full_config(self, config: RaspberryConfig) -> None:
        logger.info("Saving full Raspberry config for room_id=%s", config.room_id)

        self.config_repository.save(config)

        if getattr(config, "thresholds", None) is not None:
            self.threshold_repository.replace_all(config.thresholds)

        if getattr(config, "occupancy", None) is not None:
            self.occupancy_repository.replace_all(config.occupancy)

        assignments = getattr(config, "sensor_station_assignments", None)
        if assignments is not None:
            self.sensor_station_assignment_repository.replace_for_room(
                config.room_id,
                assignments,
            )

        logger.info(
            "Saved full Raspberry config for room_id=%s with %d sensor station assignments",
            config.room_id,
            len(assignments or []),
        )

    async def run_pending_syncs(self, raspberry_id: str) -> None:
        if self.pending_updates.full_sync or self.pending_updates.config:
            await self.sync_config(raspberry_id)

        if self.pending_updates.full_sync or self.pending_updates.thresholds:
            await self.sync_thresholds(raspberry_id)

        if self.pending_updates.full_sync or self.pending_updates.occupancy:
            await self.sync_occupancy(raspberry_id)

        if self.pending_updates.full_sync or self.pending_updates.sensor_station_assignments:
            await self.sync_sensor_station_assignments(raspberry_id)

        self.pending_updates.full_sync = False

    async def enqueue_hint(self, hint: HintMessage) -> None:
        await self.hint_queue.put(hint)

    async def hint_worker(self) -> None:
        while True:
            hint = await self.hint_queue.get()
            try:
                await self.arduino_hint_service.send_hint(hint)
            except Exception:
                logger.exception("Failed to forward hint to Arduino")
            finally:
                self.hint_queue.task_done()

    def request_threshold_sync(self) -> None:
        self.pending_updates.thresholds = True

    def request_occupancy_sync(self) -> None:
        self.pending_updates.occupancy = True

    def request_config_sync(self) -> None:
        self.pending_updates.config = True

    def request_sensor_station_assignment_sync(self) -> None:
        self.pending_updates.sensor_station_assignments = True

    def request_full_sync(self) -> None:
        self.pending_updates.full_sync = True