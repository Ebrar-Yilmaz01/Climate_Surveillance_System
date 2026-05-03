from __future__ import annotations

import logging

from app.domain.models import Measurement
from app.adapters.db.measurement_repo import MeasurementRepository
from app.adapters.db.occupancy_repo import OccupancyRepository
from main.rpi.app.services.thresholds.threshold_service import ThresholdService


logger = logging.getLogger(__name__)


class MeasurementService:
    def __init__(
        self,
        measurement_repository: MeasurementRepository,
        occupancy_repository: OccupancyRepository,
        threshold_service: ThresholdService,
    ) -> None:
        self.measurement_repository = measurement_repository
        self.occupancy_repository = occupancy_repository
        self.threshold_service = threshold_service

    def initialize(self) -> None:
        logger.info("Measurement service initialized")

    async def handle_measurement(self, measurement: Measurement) -> int | None:
        room_id = measurement.room_id
        if room_id is None:
            logger.warning(
                "Received measurement without room_id from sensor=%s",
                measurement.sensor_id,
            )
            await self.threshold_service.evaluate_measurement(measurement)
            return None

        occupancy = self.occupancy_repository.get_occupancy(room_id)
        privacy_active = occupancy.privacy_active if occupancy is not None else False

        measurement_id: int | None = None

        if privacy_active:
            logger.info(
                "Privacy active for room=%s. Measurement from sensor=%s is not persisted.",
                room_id,
                measurement.sensor_id,
            )
        else:
            measurement_id = self.measurement_repository.save_measurement(measurement)
            logger.info(
                "Stored measurement id=%s from sensor=%s room=%s",
                measurement_id,
                measurement.sensor_id,
                room_id,
            )

        await self.threshold_service.evaluate_measurement(measurement)

        return measurement_id