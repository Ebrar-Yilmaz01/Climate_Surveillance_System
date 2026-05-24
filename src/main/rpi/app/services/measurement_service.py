from __future__ import annotations

import logging

from app.adapters.db.measurement_repo import MeasurementRepository
from app.adapters.db.occupancy_repo import OccupancyRepository
from app.domain.models import Measurement, TransientMeasurementBuffer
from app.services.alerts.arduino_alert_service import ArduinoAlertService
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

        logger.info(
            "Received measurement from sensor=%s room=%s temp=%.2f humidity=%.2f air_quality=%.2f",
            measurement.sensor_id,
            room_id,
            measurement.temperature,
            measurement.humidity,
            measurement.air_quality,
        )

        if room_id is None:
            logger.warning(
                "Received measurement without room_id from sensor=%s; evaluating alerts without persistent room context",
                measurement.sensor_id,
            )
            active_alerts = await self.threshold_service.evaluate_measurement(
                measurement=measurement,
                privacy_active=False,
            )
            await self.arduino_alert_service.sync_active_alerts(active_alerts)
            logger.info(
                "Completed alert sync for sensor=%s without room_id; active_alerts=%s",
                measurement.sensor_id,
                len(active_alerts),
            )
            return None

        occupancy = self.occupancy_repository.get_occupancy(room_id)
        if occupancy is None:
            logger.warning(
                "No occupancy configuration found for room=%s; defaulting privacy_active=False",
                room_id,
            )

        privacy_active = occupancy.privacy_active if occupancy is not None else False

        self.transient_measurement_buffer.add(measurement)
        logger.debug(
            "Added measurement to transient buffer for room=%s sensor=%s",
            room_id,
            measurement.sensor_id,
        )

        measurement_id: int | None = None

        if privacy_active:
            logger.info(
                "Privacy active for room=%s. Measurement from sensor=%s will not be persisted or uploaded, but remains available for transient threshold evaluation.",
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
        logger.info(
            "Synchronized %s active alerts to Arduino for room=%s sensor=%s",
            len(active_alerts),
            room_id,
            measurement.sensor_id,
        )

        return measurement_id