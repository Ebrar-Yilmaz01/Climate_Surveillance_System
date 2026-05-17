from __future__ import annotations

from dataclasses import dataclass

from app.domain.models import Measurement, ThresholdConfig, WarningType


@dataclass(slots=True)
class ThresholdEvaluation:
    warning_type: WarningType
    actual_value: float
    threshold: float
    direction: str  # "high" | "low"


class ThresholdEvaluator:
    def evaluate(
        self,
        measurement: Measurement,
        threshold_config: ThresholdConfig,
    ) -> list[ThresholdEvaluation]:
        evaluations: list[ThresholdEvaluation] = []

        self._append_if_triggered(
            evaluations=evaluations,
            warning_type=WarningType.TEMPERATURE,
            actual_value=measurement.temperature,
            min_threshold=threshold_config.temperature_min,
            max_threshold=threshold_config.temperature_max,
        )

        self._append_if_triggered(
            evaluations=evaluations,
            warning_type=WarningType.HUMIDITY,
            actual_value=measurement.humidity,
            min_threshold=threshold_config.humidity_min,
            max_threshold=threshold_config.humidity_max,
        )

        self._append_if_below_min(
            evaluations=evaluations,
            warning_type=WarningType.AIR_QUALITY,
            actual_value=measurement.air_quality,
            min_threshold=threshold_config.air_quality_min,
        )

        return evaluations

    def _append_if_triggered(
        self,
        evaluations: list[ThresholdEvaluation],
        warning_type: WarningType,
        actual_value: float,
        min_threshold: float | None,
        max_threshold: float | None,
    ) -> None:
        if max_threshold is not None and actual_value > max_threshold:
            evaluations.append(
                ThresholdEvaluation(
                    warning_type=warning_type,
                    actual_value=actual_value,
                    threshold=max_threshold,
                    direction="high",
                )
            )
            return

        if min_threshold is not None and actual_value < min_threshold:
            evaluations.append(
                ThresholdEvaluation(
                    warning_type=warning_type,
                    actual_value=actual_value,
                    threshold=min_threshold,
                    direction="low",
                )
            )

    def _append_if_below_min(
        self,
        evaluations: list[ThresholdEvaluation],
        warning_type: WarningType,
        actual_value: float,
        min_threshold: float | None,
    ) -> None:
        if min_threshold is None:
            return

        if actual_value < min_threshold:
            evaluations.append(
                ThresholdEvaluation(
                    warning_type=warning_type,
                    actual_value=actual_value,
                    threshold=min_threshold,
                    direction="low",
                )
            )