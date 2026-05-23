from __future__ import annotations

from datetime import datetime
from unittest.mock import AsyncMock, Mock

import pytest

from app.domain.models import (
    ActiveAlert,
    Measurement,
    ThresholdConfig,
    TransientMeasurementBuffer,
    WarningType,
)
from app.services.thresholds.threshold_evaluator import ThresholdEvaluation
from app.services.thresholds.threshold_service import ThresholdService


def _measurement(
    *,
    room_id: str | None = "B-2.14",
    temperature: float = 22.0,
    humidity: float = 45.0,
    air_quality: float = 180.0,
    received_at: datetime | None = None,
) -> Measurement:
    return Measurement(
        sensor_id="S-1",
        room_id=room_id,
        temperature=temperature,
        humidity=humidity,
        air_quality=air_quality,
        received_at=received_at or datetime(2026, 5, 20, 12, 0, 0),
    )


def _active_alert(
    *,
    room_id: str = "B-2.14",
    warning_type: WarningType = WarningType.TEMPERATURE,
    end_time=None,
) -> ActiveAlert:
    return ActiveAlert(
        room_id=room_id,
        warning_type=warning_type,
        message="alert",
        threshold=26.0,
        actual_value=28.0,
        severity="medium",
        direction="high",
        start_time=datetime(2026, 5, 20, 11, 0, 0),
        end_time=end_time,
        tip_id=None,
        tip_text="tip",
    )


@pytest.fixture
def threshold_repository():
    return Mock()


@pytest.fixture
def alert_state_repository():
    return Mock()


@pytest.fixture
def measurement_repository():
    return Mock()


@pytest.fixture
def transient_measurement_buffer():
    return Mock(spec=TransientMeasurementBuffer)


@pytest.fixture
def evaluator():
    return Mock()


@pytest.fixture
def alert_factory():
    return Mock()


@pytest.fixture
def backend_alert_service():
    service = Mock()
    service.report_alert = AsyncMock()
    return service


@pytest.fixture
def service(
    threshold_repository,
    alert_state_repository,
    measurement_repository,
    transient_measurement_buffer,
    evaluator,
    alert_factory,
    backend_alert_service,
):
    return ThresholdService(
        threshold_repository=threshold_repository,
        alert_state_repository=alert_state_repository,
        measurement_repository=measurement_repository,
        transient_measurement_buffer=transient_measurement_buffer,
        evaluator=evaluator,
        alert_factory=alert_factory,
        backend_alert_service=backend_alert_service,
        median_window_size=3,
    )


@pytest.mark.asyncio
async def test_evaluate_measurement_returns_empty_list_when_room_id_is_none(service):
    measurement = _measurement(room_id=None)

    result = await service.evaluate_measurement(measurement, privacy_active=False)

    assert result == []


@pytest.mark.asyncio
async def test_evaluate_measurement_returns_empty_list_when_no_threshold_config(
    service,
    threshold_repository,
):
    measurement = _measurement()
    threshold_repository.get_threshold.return_value = None

    result = await service.evaluate_measurement(measurement, privacy_active=False)

    assert result == []
    threshold_repository.get_threshold.assert_called_once_with("B-2.14")


@pytest.mark.asyncio
async def test_evaluate_measurement_returns_existing_active_alerts_when_no_recent_measurements(
    service,
    threshold_repository,
    measurement_repository,
    alert_state_repository,
):
    measurement = _measurement()
    threshold_repository.get_threshold.return_value = ThresholdConfig(room_id="B-2.14")
    measurement_repository.get_recent_measurements.return_value = []

    active_temperature_alert = _active_alert(warning_type=WarningType.TEMPERATURE)
    alert_state_repository.get_alert.side_effect = [
        active_temperature_alert,
        None,
        None,
    ]

    result = await service.evaluate_measurement(measurement, privacy_active=False)

    assert result == [active_temperature_alert]


def test_get_recent_measurements_uses_transient_buffer_when_privacy_active(
    service,
    transient_measurement_buffer,
    measurement_repository,
):
    measurements = [
        _measurement(received_at=datetime(2026, 5, 20, 12, 0, i))
        for i in range(5)
    ]
    transient_measurement_buffer.get_recent.return_value = measurements

    result = service._get_recent_measurements("B-2.14", privacy_active=True)

    assert result == measurements[-3:]
    transient_measurement_buffer.get_recent.assert_called_once_with("B-2.14")
    measurement_repository.get_recent_measurements.assert_not_called()


def test_get_recent_measurements_uses_measurement_repository_when_privacy_inactive(
    service,
    measurement_repository,
    transient_measurement_buffer,
):
    measurements = [
        _measurement(received_at=datetime(2026, 5, 20, 12, 0, i))
        for i in range(3)
    ]
    measurement_repository.get_recent_measurements.return_value = measurements

    result = service._get_recent_measurements("B-2.14", privacy_active=False)

    assert result == measurements
    measurement_repository.get_recent_measurements.assert_called_once_with(
        room_id="B-2.14",
        limit=3,
    )
    transient_measurement_buffer.get_recent.assert_not_called()


def test_build_median_measurement_builds_median_values(service):
    current = _measurement(
        temperature=99.0,
        humidity=99.0,
        air_quality=99.0,
        received_at=datetime(2026, 5, 20, 12, 30, 0),
    )
    recent = [
        _measurement(temperature=20.0, humidity=40.0, air_quality=160.0),
        _measurement(temperature=30.0, humidity=50.0, air_quality=180.0),
        _measurement(temperature=40.0, humidity=60.0, air_quality=200.0),
    ]

    result = service._build_median_measurement(current, recent)

    assert result.sensor_id == current.sensor_id
    assert result.room_id == current.room_id
    assert result.received_at == current.received_at
    assert result.temperature == 30.0
    assert result.humidity == 50.0
    assert result.air_quality == 180.0


def test_get_active_alerts_returns_only_active_alerts(service, alert_state_repository):
    active_alert = _active_alert(warning_type=WarningType.TEMPERATURE, end_time=None)
    ended_alert = _active_alert(
        warning_type=WarningType.HUMIDITY,
        end_time=datetime(2026, 5, 20, 12, 5, 0),
    )

    alert_state_repository.get_alert.side_effect = [
        active_alert,
        ended_alert,
        None,
    ]

    result = service.get_active_alerts("B-2.14")

    assert result == [active_alert]


@pytest.mark.asyncio
async def test_apply_alert_updates_creates_and_reports_new_alert(
    service,
    alert_state_repository,
    alert_factory,
    backend_alert_service,
):
    measurement = _measurement()
    evaluation = ThresholdEvaluation(
        warning_type=WarningType.TEMPERATURE,
        actual_value=28.0,
        threshold=26.0,
        direction="high",
    )
    created_alert = _active_alert(warning_type=WarningType.TEMPERATURE)

    alert_state_repository.get_alert.side_effect = [None, None, None]
    alert_factory.create_alert.return_value = created_alert

    await service._apply_alert_updates(measurement, [evaluation])

    alert_factory.create_alert.assert_called_once_with(
        room_id="B-2.14",
        evaluation=evaluation,
        measured_at=measurement.received_at,
        existing_alert=None,
    )
    alert_state_repository.save_alert.assert_called_once_with(created_alert)
    backend_alert_service.report_alert.assert_awaited_once_with(created_alert)
    alert_state_repository.clear_alert.assert_not_called()


@pytest.mark.asyncio
async def test_apply_alert_updates_clears_existing_alert_when_value_back_in_range(
    service,
    alert_state_repository,
    backend_alert_service,
    alert_factory,
):
    measurement = _measurement()
    existing_alert = _active_alert(warning_type=WarningType.HUMIDITY)

    alert_state_repository.get_alert.side_effect = [None, existing_alert, None]

    await service._apply_alert_updates(measurement, [])

    assert existing_alert.end_time == measurement.received_at
    backend_alert_service.report_alert.assert_awaited_once_with(existing_alert)
    alert_state_repository.clear_alert.assert_called_once_with(
        "B-2.14",
        WarningType.HUMIDITY,
    )
    alert_factory.create_alert.assert_not_called()


@pytest.mark.asyncio
async def test_evaluate_measurement_aggregates_with_median_and_returns_active_alerts(
    service,
    threshold_repository,
    measurement_repository,
    evaluator,
    alert_factory,
    alert_state_repository,
    backend_alert_service,
):
    measurement = _measurement(
        temperature=100.0,
        humidity=100.0,
        air_quality=100.0,
        received_at=datetime(2026, 5, 20, 12, 30, 0),
    )
    threshold_config = ThresholdConfig(
        room_id="B-2.14",
        temperature_max=26.0,
        humidity_max=60.0,
        humidity_min=30.0,
        air_quality_min=150.0,
    )
    recent_measurements = [
        _measurement(temperature=20.0, humidity=40.0, air_quality=160.0),
        _measurement(temperature=30.0, humidity=50.0, air_quality=180.0),
        _measurement(temperature=40.0, humidity=60.0, air_quality=200.0),
    ]
    evaluation = ThresholdEvaluation(
        warning_type=WarningType.TEMPERATURE,
        actual_value=30.0,
        threshold=26.0,
        direction="high",
    )
    created_alert = _active_alert(warning_type=WarningType.TEMPERATURE)

    threshold_repository.get_threshold.return_value = threshold_config
    measurement_repository.get_recent_measurements.return_value = recent_measurements
    evaluator.evaluate.return_value = [evaluation]
    alert_state_repository.get_alert.side_effect = [None, None, None, created_alert, None, None]
    alert_factory.create_alert.return_value = created_alert

    result = await service.evaluate_measurement(measurement, privacy_active=False)

    aggregated_measurement = evaluator.evaluate.call_args.args[0]
    assert aggregated_measurement.temperature == 30.0
    assert aggregated_measurement.humidity == 50.0
    assert aggregated_measurement.air_quality == 180.0
    assert result == [created_alert]
    backend_alert_service.report_alert.assert_awaited_once_with(created_alert)