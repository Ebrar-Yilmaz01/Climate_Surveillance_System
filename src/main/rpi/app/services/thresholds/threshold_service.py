from __future__ import annotations

import logging
from statistics import median

from app.adapters.db.alert_state_repo import AlertStateRepository
from app.adapters.db.measurement_repo import MeasurementRepository
from app.adapters.db.threshold_repo import ThresholdRepository
from app.domain.models import (
    ActiveAlert,
    Measurement,
    TransientMeasurementBuffer,
    WarningType,
)
from app.services.alerts.backend_alert_service import BackendAlertService
from app.services.thresholds.alert_factory import AlertFactory
from app.services.thresholds.threshold_evaluator import (
    ThresholdEvaluation,
    ThresholdEvaluator,
)

logger = logging.getLogger(__name__)


class ThresholdService:
    def __init__(
        self,
        threshold_repository: ThresholdRepository,
        alert_state_repository: AlertStateRepository,
        measurement_repository: MeasurementRepository,
        transient_measurement_buffer: TransientMeasurementBuffer,
        evaluator: ThresholdEvaluator | None = None,
        alert_factory: AlertFactory | None = None,
        backend_alert_service: BackendAlertService | None = None,
        median_window_size: int = 5,
    ) -> None:
        self.threshold_repository = threshold_repository
        self.alert_state_repository = alert_state_repository
        self.measurement_repository = measurement_repository
        self.transient_measurement_buffer = transient_measurement_buffer
        self.evaluator = evaluator or ThresholdEvaluator()
        self.alert_factory = alert_factory or AlertFactory()
        self.backend_alert_service = backend_alert_service
        self.median_window_size = median_window_size

    async def evaluate_measurement(
        self,
        measurement: Measurement,
        privacy_active: bool,
    ) -> list[ActiveAlert]:
        room_id = measurement.room_id
        if room_id is None:
            logger.warning(
                "Skipping threshold evaluation because measurement has no room_id (sensor=%s)",
                measurement.sensor_id,
            )
            return []

        logger.debug(
            "Starting threshold evaluation for room=%s sensor=%s privacy_active=%s",
            room_id,
            measurement.sensor_id,
            privacy_active,
        )

        threshold_config = self.threshold_repository.get_threshold(room_id)
        if threshold_config is None:
            logger.warning("No threshold config found for room=%s", room_id)
            return []

        recent_measurements = self._get_recent_measurements(
            room_id=room_id,
            privacy_active=privacy_active,
        )

        if not recent_measurements:
            logger.debug("No recent measurements found for room=%s", room_id)
            return self.get_active_alerts(room_id)

        aggregated_measurement = self._build_median_measurement(
            current_measurement=measurement,
            recent_measurements=recent_measurements,
        )

        logger.debug(
            "Evaluating median measurement for room=%s using %s values: temp=%.2f humidity=%.2f air_quality=%.2f",
            room_id,
            len(recent_measurements),
            aggregated_measurement.temperature,
            aggregated_measurement.humidity,
            aggregated_measurement.air_quality,
        )

        evaluations = self.evaluator.evaluate(
            aggregated_measurement,
            threshold_config,
        )

        logger.debug(
            "Threshold evaluation completed for room=%s with %s active violations",
            room_id,
            len(evaluations),
        )

        await self._apply_alert_updates(aggregated_measurement, evaluations)
        return self.get_active_alerts(room_id)

    def get_active_alerts(self, room_id: str) -> list[ActiveAlert]:
        alerts: list[ActiveAlert] = []

        for warning_type in (
            WarningType.TEMPERATURE,
            WarningType.HUMIDITY,
            WarningType.AIR_QUALITY,
        ):
            alert = self.alert_state_repository.get_alert(room_id, warning_type)
            if alert is not None and getattr(alert, "end_time", None) is None:
                alerts.append(alert)

        return alerts

    def _get_recent_measurements(
        self,
        room_id: str,
        privacy_active: bool,
    ) -> list[Measurement]:
        if privacy_active:
            measurements = self.transient_measurement_buffer.get_recent(room_id)
            logger.debug(
                "Using transient measurement buffer for room=%s with %s values",
                room_id,
                len(measurements),
            )
            return measurements[-self.median_window_size:]

        measurements = self.measurement_repository.get_recent_measurements(
            room_id=room_id,
            limit=self.median_window_size,
        )
        logger.debug(
            "Using persistent measurements for room=%s with %s values",
            room_id,
            len(measurements),
        )
        return measurements

    def _build_median_measurement(
        self,
        current_measurement: Measurement,
        recent_measurements: list[Measurement],
    ) -> Measurement:
        return Measurement(
            sensor_id=current_measurement.sensor_id,
            room_id=current_measurement.room_id,
            temperature=median([m.temperature for m in recent_measurements]),
            humidity=median([m.humidity for m in recent_measurements]),
            air_quality=median([m.air_quality for m in recent_measurements]),
            received_at=current_measurement.received_at,
        )

    async def _apply_alert_updates(
        self,
        measurement: Measurement,
        evaluations: list[ThresholdEvaluation],
    ) -> None:
        room_id = measurement.room_id
        if room_id is None:
            return

        active_evaluations = {
            evaluation.warning_type: evaluation
            for evaluation in evaluations
        }

        for warning_type in (
            WarningType.TEMPERATURE,
            WarningType.HUMIDITY,
            WarningType.AIR_QUALITY,
        ):
            evaluation = active_evaluations.get(warning_type)
            existing_alert = self.alert_state_repository.get_alert(room_id, warning_type)

            if evaluation is not None:
                alert = self.alert_factory.create_alert(
                    room_id=room_id,
                    evaluation=evaluation,
                    measured_at=measurement.received_at,
                    existing_alert=existing_alert,
                )

                self.alert_state_repository.save_alert(alert)

                if self.backend_alert_service is not None:
                    try:
                        await self.backend_alert_service.report_alert(alert)
                        logger.info(
                            "Reported active threshold alert to backend room=%s type=%s",
                            room_id,
                            warning_type.value,
                        )
                    except Exception:
                        logger.exception(
                            "Failed to report active threshold alert to backend room=%s type=%s",
                            room_id,
                            warning_type.value,
                        )

                logger.info(
                    "Active threshold violation in room=%s type=%s median=%s threshold=%s direction=%s severity=%s",
                    room_id,
                    warning_type.value,
                    evaluation.actual_value,
                    evaluation.threshold,
                    evaluation.direction,
                    alert.severity,
                )
                continue

            if existing_alert is not None:
                existing_alert.end_time = measurement.received_at

                if self.backend_alert_service is not None:
                    try:
                        await self.backend_alert_service.report_alert(existing_alert)
                        logger.info(
                            "Reported cleared threshold alert to backend room=%s type=%s",
                            room_id,
                            warning_type.value,
                        )
                    except Exception:
                        logger.exception(
                            "Failed to report cleared threshold alert to backend room=%s type=%s",
                            room_id,
                            warning_type.value,
                        )

                self.alert_state_repository.clear_alert(room_id, warning_type)

                logger.info(
                    "Cleared threshold alert in room=%s type=%s median back in range",
                    room_id,
                    warning_type.value,
                )