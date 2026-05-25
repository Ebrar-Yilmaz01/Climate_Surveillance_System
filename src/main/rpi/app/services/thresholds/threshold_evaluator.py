"""
Threshold evaluation helpers for climate measurements.

This module evaluates single measurements against configured threshold
limits and returns the triggered warning types in a compact result format.
"""

from __future__ import annotations

from dataclasses import dataclass

from app.domain.models import Measurement, ThresholdConfig, WarningType


@dataclass(slots=True)
class ThresholdEvaluation:
    """
    Represents a single threshold violation result.

    The evaluation stores the warning type, the measured value, the
    triggered threshold, and the direction of the violation.
    """

    warning_type: WarningType
    actual_value: float
    threshold: float
    direction: str  # "high" | "low"


class ThresholdEvaluator:
    """
    Evaluates measurements against a room's configured threshold values.
    """

    def evaluate(
        self,
        measurement: Measurement,
        threshold_config: ThresholdConfig,
    ) -> list[ThresholdEvaluation]:
        """
        Evaluates a measurement against all supported threshold types.

        Temperature and humidity are checked against both minimum and
        maximum thresholds. Air quality is checked against a minimum
        threshold only.

        :param measurement: measurement to evaluate
        :param threshold_config: threshold configuration for the room
        :return: list of triggered threshold evaluations
        """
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
        """
        Appends a threshold evaluation if a min or max limit is violated.

        The upper bound is checked first. If the value exceeds the maximum,
        a high-direction evaluation is created. Otherwise the minimum is
        checked for a low-direction evaluation.

        :param evaluations: mutable list of current evaluations
        :param warning_type: warning category to evaluate
        :param actual_value: measured value
        :param min_threshold: minimum allowed threshold
        :param max_threshold: maximum allowed threshold
        """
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
        """
        Appends a low-direction evaluation if the value falls below a minimum.

        This helper is used for warning types that only have a lower bound.

        :param evaluations: mutable list of current evaluations
        :param warning_type: warning category to evaluate
        :param actual_value: measured value
        :param min_threshold: minimum allowed threshold
        """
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