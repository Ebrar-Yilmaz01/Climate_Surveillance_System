from __future__ import annotations

from datetime import datetime

from app.domain.models import ActiveAlert, WarningType
from main.rpi.app.services.thresholds.threshold_evaluator import ThresholdEvaluation


class AlertFactory:
    def create_alert(
        self,
        room_id: str,
        evaluation: ThresholdEvaluation,
        measured_at: datetime,
        existing_alert: ActiveAlert | None = None,
    ) -> ActiveAlert:
        return ActiveAlert(
            room_id=room_id,
            warning_type=evaluation.warning_type,
            message=self._build_message(evaluation),
            threshold=evaluation.threshold,
            actual_value=evaluation.actual_value,
            severity=self._build_severity(evaluation),
            start_time=existing_alert.start_time if existing_alert is not None else measured_at,
            end_time=None,
            tip_id=None,
            tip_text=self._build_tip_text(evaluation),
        )

    def _build_severity(self, evaluation: ThresholdEvaluation) -> str:
        deviation = abs(evaluation.actual_value - evaluation.threshold)

        if deviation >= self._major_deviation(evaluation.threshold):
            return "high"
        if deviation >= self._minor_deviation(evaluation.threshold):
            return "medium"
        return "low"

    @staticmethod
    def _minor_deviation(threshold: float) -> float:
        return max(abs(threshold) * 0.05, 1.0)

    @staticmethod
    def _major_deviation(threshold: float) -> float:
        return max(abs(threshold) * 0.10, 2.0)

    def _build_message(self, evaluation: ThresholdEvaluation) -> str:
        label = self._label_for_warning_type(evaluation.warning_type)
        relation = "über" if evaluation.direction == "high" else "unter"

        return (
            f"{label} ist {relation} dem Grenzwert "
            f"({evaluation.actual_value:.2f} bei Grenzwert {evaluation.threshold:.2f})."
        )

    def _build_tip_text(self, evaluation: ThresholdEvaluation) -> str:
        if evaluation.warning_type == WarningType.TEMPERATURE:
            if evaluation.direction == "high":
                return "Stoßlüften oder Heiz-/Kühlleistung prüfen."
            return "Heizung prüfen und Raumtemperatur erhöhen."

        if evaluation.warning_type == WarningType.HUMIDITY:
            if evaluation.direction == "high":
                return "Lüften empfohlen, um die Luftfeuchtigkeit zu senken."
            return "Luftfeuchtigkeit erhöhen, z.B. durch Befeuchter oder Pflanzen."

        if evaluation.warning_type == WarningType.AIR_QUALITY:
            return "Stoßlüften empfohlen, um die Luftqualität zu verbessern."

        return "Raumklima prüfen."

    @staticmethod
    def _label_for_warning_type(warning_type: WarningType) -> str:
        if warning_type == WarningType.TEMPERATURE:
            return "Temperatur"
        if warning_type == WarningType.HUMIDITY:
            return "Luftfeuchtigkeit"
        if warning_type == WarningType.AIR_QUALITY:
            return "Luftqualität"
        return "Messwert"