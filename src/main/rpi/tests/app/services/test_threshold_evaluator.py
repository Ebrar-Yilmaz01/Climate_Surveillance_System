from __future__ import annotations

from datetime import datetime

from app.domain.models import Measurement, ThresholdConfig, WarningType
from app.services.thresholds.threshold_evaluator import ThresholdEvaluator


def _measurement(
    *,
    temperature: float = 22.0,
    humidity: float = 45.0,
    air_quality: float = 200.0,
    room_id: str = "B-2.14",
) -> Measurement:
    return Measurement(
        sensor_id="S-1",
        room_id=room_id,
        temperature=temperature,
        humidity=humidity,
        air_quality=air_quality,
        received_at=datetime(2026, 5, 20, 12, 0, 0),
    )


def _threshold_config() -> ThresholdConfig:
    return ThresholdConfig(
        room_id="B-2.14",
        temperature_max=26.0,
        temperature_min=18.0,
        humidity_max=60.0,
        humidity_min=30.0,
        air_quality_min=150.0,
    )


def test_evaluate_returns_empty_list_when_all_values_in_range():
    evaluator = ThresholdEvaluator()
    measurement = _measurement(temperature=22.0, humidity=45.0, air_quality=200.0)
    threshold_config = _threshold_config()

    result = evaluator.evaluate(measurement, threshold_config)

    assert result == []


def test_evaluate_returns_temperature_high_when_above_max():
    evaluator = ThresholdEvaluator()
    measurement = _measurement(temperature=27.5)
    threshold_config = _threshold_config()

    result = evaluator.evaluate(measurement, threshold_config)

    assert len(result) == 1
    assert result[0].warning_type == WarningType.TEMPERATURE
    assert result[0].actual_value == 27.5
    assert result[0].threshold == 26.0
    assert result[0].direction == "high"


def test_evaluate_returns_temperature_low_when_below_min():
    evaluator = ThresholdEvaluator()
    measurement = _measurement(temperature=16.5)
    threshold_config = _threshold_config()

    result = evaluator.evaluate(measurement, threshold_config)

    assert len(result) == 1
    assert result[0].warning_type == WarningType.TEMPERATURE
    assert result[0].actual_value == 16.5
    assert result[0].threshold == 18.0
    assert result[0].direction == "low"


def test_evaluate_returns_humidity_high_when_above_max():
    evaluator = ThresholdEvaluator()
    measurement = _measurement(humidity=65.0)
    threshold_config = _threshold_config()

    result = evaluator.evaluate(measurement, threshold_config)

    assert len(result) == 1
    assert result[0].warning_type == WarningType.HUMIDITY
    assert result[0].actual_value == 65.0
    assert result[0].threshold == 60.0
    assert result[0].direction == "high"


def test_evaluate_returns_humidity_low_when_below_min():
    evaluator = ThresholdEvaluator()
    measurement = _measurement(humidity=25.0)
    threshold_config = _threshold_config()

    result = evaluator.evaluate(measurement, threshold_config)

    assert len(result) == 1
    assert result[0].warning_type == WarningType.HUMIDITY
    assert result[0].actual_value == 25.0
    assert result[0].threshold == 30.0
    assert result[0].direction == "low"


def test_evaluate_returns_air_quality_low_when_below_min():
    evaluator = ThresholdEvaluator()
    measurement = _measurement(air_quality=120.0)
    threshold_config = _threshold_config()

    result = evaluator.evaluate(measurement, threshold_config)

    assert len(result) == 1
    assert result[0].warning_type == WarningType.AIR_QUALITY
    assert result[0].actual_value == 120.0
    assert result[0].threshold == 150.0
    assert result[0].direction == "low"


def test_evaluate_returns_multiple_evaluations_when_multiple_thresholds_are_violated():
    evaluator = ThresholdEvaluator()
    measurement = _measurement(
        temperature=29.0,
        humidity=25.0,
        air_quality=120.0,
    )
    threshold_config = _threshold_config()

    result = evaluator.evaluate(measurement, threshold_config)

    assert len(result) == 3
    assert {evaluation.warning_type for evaluation in result} == {
        WarningType.TEMPERATURE,
        WarningType.HUMIDITY,
        WarningType.AIR_QUALITY,
    }


def test_evaluate_does_not_trigger_when_value_equals_threshold():
    evaluator = ThresholdEvaluator()
    measurement = _measurement(
        temperature=26.0,
        humidity=30.0,
        air_quality=150.0,
    )
    threshold_config = _threshold_config()

    result = evaluator.evaluate(measurement, threshold_config)

    assert result == []