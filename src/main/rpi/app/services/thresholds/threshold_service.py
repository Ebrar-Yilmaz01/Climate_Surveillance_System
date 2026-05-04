from __future__ import annotations

import logging

from app.adapters.db.alert_state_repo import AlertStateRepository
from app.adapters.db.threshold_repo import ThresholdRepository
from app.domain.models import ActiveAlert, Measurement, WarningType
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
        evaluator: ThresholdEvaluator | None = None,
        alert_factory: AlertFactory | None = None,
        hysteresis_margin: float = 0.5,
        air_quality_hysteresis_margin: float = 5.0,
    ) -> None:
        self.threshold_repository = threshold_repository
        self.alert_state_repository = alert_state_repository
        self.evaluator = evaluator or ThresholdEvaluator()
        self.alert_factory = alert_factory or AlertFactory()
        self.hysteresis_margin = hysteresis_margin
        self.air_quality_hysteresis_margin = air_quality_hysteresis_margin

    async def evaluate_measurement(self, measurement: Measurement) -> list[ActiveAlert]:
        room_id = measurement.room_id
        if room_id is None:
            logger.warning(
                "Skipping threshold evaluation because measurement has no room_id "
                "(sensor=%s)",
                measurement.sensor_id,
            )
            return []

        threshold_config = self.threshold_repository.get_threshold(room_id)
        if threshold_config is None:
            logger.debug("No threshold config found for room=%s", room_id)
            return []

        evaluations = self.evaluator.evaluate(measurement, threshold_config)
        self._apply_alert_updates(measurement, evaluations)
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

    def _apply_alert_updates(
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

                logger.info(
                    "Active threshold violation in room=%s type=%s actual=%s threshold=%s direction=%s",
                    room_id,
                    warning_type.value,
                    evaluation.actual_value,
                    evaluation.threshold,
                    evaluation.direction,
                )
                continue

            if existing_alert is not None and self._should_clear_alert(existing_alert, measurement):
                self.alert_state_repository.clear_alert(room_id, warning_type)
                logger.info(
                    "Cleared threshold alert in room=%s type=%s current_value back in range",
                    room_id,
                    warning_type.value,
                )

    def _should_clear_alert(
        self,
        alert: ActiveAlert,
        measurement: Measurement,
    ) -> bool:
        current_value = self._current_value_for_warning_type(measurement, alert.warning_type)
        margin = self._margin_for_warning_type(alert.warning_type)

        if current_value is None:
            return False

        if current_value >= alert.threshold:
            return current_value <= alert.threshold - margin

        return current_value >= alert.threshold + margin

    def _current_value_for_warning_type(
        self,
        measurement: Measurement,
        warning_type: WarningType,
    ) -> float | None:
        if warning_type == WarningType.TEMPERATURE:
            return measurement.temperature
        if warning_type == WarningType.HUMIDITY:
            return measurement.humidity
        if warning_type == WarningType.AIR_QUALITY:
            return measurement.air_quality
        return None

    def _margin_for_warning_type(self, warning_type: WarningType) -> float:
        if warning_type == WarningType.AIR_QUALITY:
            return self.air_quality_hysteresis_margin
        return self.hysteresis_margin