from __future__ import annotations

import logging

from app.adapters.db.repo import SQLiteRepository
from app.domain.models import Measurement

logger = logging.getLogger(__name__)


class IngestService:
    def __init__(self, repository: SQLiteRepository) -> None:
        self.repository = repository

    def initialize(self) -> None:
        self.repository.initialize()
        logger.info("Ingest service initialized repository")

    async def handle_measurement(self, measurement: Measurement) -> int:
        measurement_id = self.repository.save_measurement(measurement)
        logger.info(
            "Stored measurement id=%s from sensor=%s room=%s",
            measurement_id,
            measurement.sensor_id,
            measurement.room_id,
        )
        return measurement_id