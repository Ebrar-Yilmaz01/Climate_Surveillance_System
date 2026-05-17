from __future__ import annotations

import logging

from app.adapters.db.measurement_repo import MeasurementRepository
from app.adapters.db.occupancy_repo import OccupancyRepository
from app.domain.models import Measurement, TransientMeasurementBuffer
from main.rpi.app.services.alerts.arduino_alert_service import ArduinoAlertService
from app.services.thresholds.threshold_service import ThresholdService

logger = logging.getLogger(__name__)


class MeasurementService:
    def __init__(
        self,
        measurement_repository: MeasurementRepository,
        occupancy_repository: OccupancyRepository,
        threshold_service: ThresholdService,
        arduino_alert_service: ArduinoAlertService,
        transient_measurement_buffer: TransientMeasurementBuffer,
    ) -> None:
        self.measurement_repository = measurement_repository
        self.occupancy_repository = occupancy_repository
        self.threshold_service = threshold_service
        self.arduino_alert_service = arduino_alert_service
        self.transient_measurement_buffer = transient_measurement_buffer

    def initialize(self) -> None:
        logger.info("Measurement service initialized")

    async def handle_measurement(self, measurement: Measurement) -> int | None:
        room_id = measurement.room_id
        if room_id is None:
            logger.warning(
                "Received measurement without room_id from sensor=%s",
                measurement.sensor_id,
            )
            active_alerts = await self.threshold_service.evaluate_measurement(
                measurement=measurement,
                privacy_active=False,
            )
            await self.arduino_alert_service.sync_active_alerts(active_alerts)
            return None

        occupancy = self.occupancy_repository.get_occupancy(room_id)
        privacy_active = occupancy.privacy_active if occupancy is not None else False

        self.transient_measurement_buffer.add(measurement)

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

        active_alerts = await self.threshold_service.evaluate_measurement(
            measurement=measurement,
            privacy_active=privacy_active,
        )
        await self.arduino_alert_service.sync_active_alerts(active_alerts)

        return measurement_id