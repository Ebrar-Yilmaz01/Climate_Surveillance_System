from __future__ import annotations

from datetime import datetime, timezone
from unittest.mock import AsyncMock, MagicMock

import pytest

from app.domain.models import Measurement, RoomOccupancy, TransientMeasurementBuffer
from app.services.measurement_service import MeasurementService


@pytest.fixture
def measurement() -> Measurement:
    return Measurement(
        sensor_id="sensor-1",
        room_id="room-101",
        temperature=22.5,
        humidity=45.0,
        air_quality=800.0,
        received_at=datetime(2026, 5, 18, 12, 0, 0, tzinfo=timezone.utc),
        sequence_number=7,
    )


@pytest.fixture
def measurement_repository() -> MagicMock:
    repo = MagicMock()
    repo.save_measurement.return_value = 123
    return repo


@pytest.fixture
def occupancy_repository() -> MagicMock:
    return MagicMock()


@pytest.fixture
def threshold_service() -> MagicMock:
    service = MagicMock()
    service.evaluate_measurement = AsyncMock(return_value=["alert-1"])
    return service


@pytest.fixture
def arduino_alert_service() -> MagicMock:
    service = MagicMock()
    service.sync_active_alerts = AsyncMock(return_value=["CMD_RED"])
    return service


@pytest.fixture
def transient_measurement_buffer() -> MagicMock:
    return MagicMock(spec=TransientMeasurementBuffer)


@pytest.fixture
def service(
    measurement_repository: MagicMock,
    occupancy_repository: MagicMock,
    threshold_service: MagicMock,
    arduino_alert_service: MagicMock,
    transient_measurement_buffer: MagicMock,
) -> MeasurementService:
    return MeasurementService(
        measurement_repository=measurement_repository,
        occupancy_repository=occupancy_repository,
        threshold_service=threshold_service,
        arduino_alert_service=arduino_alert_service,
        transient_measurement_buffer=transient_measurement_buffer,
    )


@pytest.mark.asyncio
async def test_handle_measurement_without_room_id_returns_none_and_does_not_persist(
    service: MeasurementService,
    measurement_repository: MagicMock,
    occupancy_repository: MagicMock,
    threshold_service: MagicMock,
    arduino_alert_service: MagicMock,
    transient_measurement_buffer: MagicMock,
    measurement: Measurement,
) -> None:
    measurement.room_id = None

    result = await service.handle_measurement(measurement)

    assert result is None
    occupancy_repository.get_occupancy.assert_not_called()
    transient_measurement_buffer.add.assert_not_called()
    measurement_repository.save_measurement.assert_not_called()
    threshold_service.evaluate_measurement.assert_awaited_once_with(
        measurement=measurement,
        privacy_active=False,
    )
    arduino_alert_service.sync_active_alerts.assert_awaited_once_with(["alert-1"])


@pytest.mark.asyncio
async def test_handle_measurement_without_occupancy_persists_and_returns_measurement_id(
    service: MeasurementService,
    measurement_repository: MagicMock,
    occupancy_repository: MagicMock,
    threshold_service: MagicMock,
    arduino_alert_service: MagicMock,
    transient_measurement_buffer: MagicMock,
    measurement: Measurement,
) -> None:
    occupancy_repository.get_occupancy.return_value = None

    result = await service.handle_measurement(measurement)

    assert result == 123
    occupancy_repository.get_occupancy.assert_called_once_with("room-101")
    transient_measurement_buffer.add.assert_called_once_with(measurement)
    measurement_repository.save_measurement.assert_called_once_with(measurement)
    threshold_service.evaluate_measurement.assert_awaited_once_with(
        measurement=measurement,
        privacy_active=False,
    )
    arduino_alert_service.sync_active_alerts.assert_awaited_once_with(["alert-1"])


@pytest.mark.asyncio
async def test_handle_measurement_with_privacy_active_does_not_persist(
    service: MeasurementService,
    measurement_repository: MagicMock,
    occupancy_repository: MagicMock,
    threshold_service: MagicMock,
    arduino_alert_service: MagicMock,
    transient_measurement_buffer: MagicMock,
    measurement: Measurement,
) -> None:
    occupancy_repository.get_occupancy.return_value = RoomOccupancy(
        room_id="room-101",
        min_occupancy_required=1,
        current_occupancy=2,
        privacy_active=True,
    )

    result = await service.handle_measurement(measurement)

    assert result is None
    occupancy_repository.get_occupancy.assert_called_once_with("room-101")
    transient_measurement_buffer.add.assert_called_once_with(measurement)
    measurement_repository.save_measurement.assert_not_called()
    threshold_service.evaluate_measurement.assert_awaited_once_with(
        measurement=measurement,
        privacy_active=True,
    )
    arduino_alert_service.sync_active_alerts.assert_awaited_once_with(["alert-1"])


@pytest.mark.asyncio
async def test_handle_measurement_with_privacy_inactive_persists_and_returns_id(
    service: MeasurementService,
    measurement_repository: MagicMock,
    occupancy_repository: MagicMock,
    threshold_service: MagicMock,
    arduino_alert_service: MagicMock,
    transient_measurement_buffer: MagicMock,
    measurement: Measurement,
) -> None:
    occupancy_repository.get_occupancy.return_value = RoomOccupancy(
        room_id="room-101",
        min_occupancy_required=1,
        current_occupancy=0,
        privacy_active=False,
    )

    result = await service.handle_measurement(measurement)

    assert result == 123
    occupancy_repository.get_occupancy.assert_called_once_with("room-101")
    transient_measurement_buffer.add.assert_called_once_with(measurement)
    measurement_repository.save_measurement.assert_called_once_with(measurement)
    threshold_service.evaluate_measurement.assert_awaited_once_with(
        measurement=measurement,
        privacy_active=False,
    )
    arduino_alert_service.sync_active_alerts.assert_awaited_once_with(["alert-1"])