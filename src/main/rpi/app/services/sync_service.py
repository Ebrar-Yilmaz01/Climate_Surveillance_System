from __future__ import annotations

import logging
import asyncio
from dataclasses import dataclass

from app.adapters.http.backend_client import BackendClient
from app.adapters.db.measurement_repo import MeasurementRepository
from app.adapters.db.threshold_repo import ThresholdRepository
from app.adapters.db.occupancy_repo import OccupancyRepository
from app.adapters.db.config_repo import ConfigRepository
from app.adapters.http.mappers.measurement_mapper import MeasurementMapper
from app.adapters.http.mappers.threshold_mapper import ThresholdMapper
from app.adapters.http.mappers.config_mapper import ConfigMapper
from .arduino_hint_service import ArduinoHintService
from app.domain.models import HintMessage, RaspberryConfig

logger = logging.getLogger(__name__)


@dataclass(slots=True)
class PendingUpdates:
    thresholds: bool = False
    occupancy: bool = False
    config: bool = False
    full_sync: bool = False


class SyncService:
    def __init__(
        self,
        backend_client: BackendClient,
        measurement_repository: MeasurementRepository,
        threshold_repository: ThresholdRepository,
        occupancy_repository: OccupancyRepository,
        config_repository: ConfigRepository,
        arduino_hint_service: ArduinoHintService,
    ) -> None:
        self.backend_client = backend_client
        self.measurement_repository = measurement_repository
        self.threshold_repository = threshold_repository
        self.occupancy_repository = occupancy_repository
        self.config_repository = config_repository
        self.pending_updates = PendingUpdates()
        self.arduino_hint_service = arduino_hint_service
        self.hint_queue: asyncio.Queue[HintMessage] = asyncio.Queue()

    async def upload_pending_measurements(self, raspberry_id: str) -> int:
        measurements = self.measurement_repository.get_unsynced_measurements()
        if not measurements:
            return 0

        dtos = [MeasurementMapper.to_dto(m) for m in measurements]
        uploaded_ids = await self.backend_client.upload_measurements(
            raspberry_id=raspberry_id,
            measurements=dtos,
        )

        self.measurement_repository.mark_as_synced(uploaded_ids)
        logger.info("Uploaded %s measurements", len(uploaded_ids))
        return len(uploaded_ids)

    async def sync_thresholds(self, raspberry_id: str) -> None:
        threshold_dtos = await self.backend_client.fetch_thresholds(raspberry_id)
        thresholds = [ThresholdMapper.from_dto(dto) for dto in threshold_dtos]
        self.threshold_repository.replace_all(thresholds)
        self.pending_updates.thresholds = False

    async def sync_occupancy(self, raspberry_id: str) -> None:
        occupancy_dtos = await self.backend_client.fetch_occupancies(raspberry_id)
        occupancies = [ConfigMapper.occupancy_from_dto(dto) for dto in occupancy_dtos]
        self.occupancy_repository.replace_all(occupancies)
        self.pending_updates.occupancy = False

    async def sync_config(self, raspberry_id: str) -> None:
        config_dto = await self.backend_client.fetch_config(raspberry_id)
        config = ConfigMapper.config_from_dto(config_dto)
        self.config_repository.save(config)
        self.pending_updates.config = False

    async def save_full_config(self, config: RaspberryConfig) -> None:
        logger.info("Saving full Raspberry config for room_id=%s", config.room_id)

        self.config_repository.save(config)

        if config.thresholds is not None:
            self.threshold_repository.save(config.thresholds)

        if config.occupancy is not None:
            self.occupancy_repository.save(config.occupancy)

        self.sensor_station_assignment_repository.replace_for_room(
            config.room_id,
            config.sensor_stations,
        )

        logger.info(
            "Saved full Raspberry config for room_id=%s with %d sensor station assignments",
            config.room_id,
            len(config.sensor_stations),
        )

    async def run_pending_syncs(self, raspberry_id: str) -> None:
        if self.pending_updates.full_sync or self.pending_updates.config:
            await self.sync_config(raspberry_id)

        if self.pending_updates.full_sync or self.pending_updates.thresholds:
            await self.sync_thresholds(raspberry_id)

        if self.pending_updates.full_sync or self.pending_updates.occupancy:
            await self.sync_occupancy(raspberry_id)

        self.pending_updates.full_sync = False

    async def enqueue_hint(self, hint: HintMessage) -> None:
        await self.hint_queue.put(hint)

    async def hint_worker(self) -> None:
        while True:
            hint = await self.hint_queue.get()
            try:
                await self.arduino_hint_service.send_hint(hint)
            finally:
                self.hint_queue.task_done()

    def request_threshold_sync(self) -> None:
        self.pending_updates.thresholds = True

    def request_occupancy_sync(self) -> None:
        self.pending_updates.occupancy = True

    def request_config_sync(self) -> None:
        self.pending_updates.config = True

    def request_full_sync(self) -> None:
        self.pending_updates.full_sync = True