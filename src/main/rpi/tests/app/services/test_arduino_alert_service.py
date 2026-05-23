from __future__ import annotations

from datetime import datetime, timezone
from unittest.mock import AsyncMock, Mock, call

import pytest

from app.adapters.ble.ble_client import BleClimateClient
from app.adapters.ble.command_builder import CommandBuilder
from app.domain.models import ActiveAlert, WarningType
from app.services.alerts.arduino_alert_service import ArduinoAlertService


class CommandBuilderStub:
    def __init__(self, base="CMD"):
        self._base = base

    def commands_for_active_alerts(self, alerts: list[ActiveAlert]) -> list[str]:
        return [f"{self._base}_ALERT_{i}" for i in range(len(alerts))]

    def command_for_test(self) -> str:
        return f"{self._base}_TEST"

    def command_for_webapp_disconnected(self) -> str:
        return f"{self._base}_DISCONNECTED"

    def command_for_frontend_message(self, text: str) -> str | None:
        if "none" in text.lower():
            return None
        return f"{self._base}_FRONT_{text}"

    def command_for_reset_all(self) -> str:
        return f"{self._base}_RESET_ALL"


@pytest.fixture
def ble_client():
    client = Mock(spec=BleClimateClient)
    client.send_command = AsyncMock()
    return client


@pytest.fixture
def default_mapper():
    return CommandBuilder()


@pytest.fixture
def stub_mapper():
    return CommandBuilderStub("STUB")


@pytest.fixture
def alert_state_repo():
    repo = Mock()
    repo.get_alert = Mock()
    return repo


@pytest.fixture
def active_alert():
    def _make(
        room_id="01",
        warning_type: WarningType = WarningType.TEMPERATURE,
        end_time: datetime | None = None,
    ) -> ActiveAlert:
        return ActiveAlert(
            room_id=room_id,
            warning_type=warning_type,
            message="Temperature too high",
            threshold=25.0,
            actual_value=29.3,
            severity="warning",
            direction="above",
            start_time=datetime(2026, 5, 22, 0, 0, 0, tzinfo=timezone.utc),
            end_time=end_time,
            tip_id=None,
            tip_text=None,
        )

    return _make


@pytest.fixture
def alert_service(ble_client, default_mapper, alert_state_repo):
    return ArduinoAlertService(
        ble_client=ble_client,
        mapper=default_mapper,
        alert_state_repository=alert_state_repo,
    )


@pytest.mark.asyncio
async def test_sync_active_alerts_empty_list(alert_service, ble_client, caplog):
    result = await alert_service.sync_active_alerts([])
    assert result == []
    ble_client.send_command.assert_not_awaited()
    assert caplog.text == ""


@pytest.mark.asyncio
async def test_sync_active_alerts_sends_all_commands(alert_service, ble_client, active_alert):
    alert1 = active_alert(room_id="01", warning_type=WarningType.TEMPERATURE, end_time=None)
    alert2 = active_alert(
        room_id="01",
        warning_type=WarningType.HUMIDITY,
        end_time=datetime(2026, 5, 22, 1, 0, 0, tzinfo=timezone.utc),
    )
    alert3 = active_alert(room_id="01", warning_type=WarningType.AIR_QUALITY, end_time=None)

    alert_service.mapper.commands_for_active_alerts = Mock(
        return_value=["CMD_ALERT_0", "CMD_ALERT_1", "CMD_ALERT_2"]
    )

    result = await alert_service.sync_active_alerts([alert1, alert2, alert3])

    assert result == ["CMD_ALERT_0", "CMD_ALERT_1", "CMD_ALERT_2"]
    alert_service.mapper.commands_for_active_alerts.assert_called_once_with([alert1, alert2, alert3])
    assert ble_client.send_command.await_count == 3
    ble_client.send_command.assert_has_awaits(
        [call("CMD_ALERT_0"), call("CMD_ALERT_1"), call("CMD_ALERT_2")]
    )


@pytest.mark.asyncio
async def test_sync_active_alerts_ble_error_logs_and_rethrows(alert_service, ble_client, active_alert):
    alert1 = active_alert(end_time=None)
    alert_service.mapper.commands_for_active_alerts = Mock(return_value=["CMD_ALERT_0"])
    ble_client.send_command = AsyncMock(side_effect=RuntimeError("BLE timeout"))

    with pytest.raises(RuntimeError, match="BLE timeout"):
        await alert_service.sync_active_alerts([alert1])

    alert_service.mapper.commands_for_active_alerts.assert_called_once_with([alert1])
    ble_client.send_command.assert_awaited_once_with("CMD_ALERT_0")


@pytest.mark.asyncio
async def test_sync_room_alerts_raises_when_no_repo():
    ble_client = Mock()
    ble_client.send_command = AsyncMock()
    service = ArduinoAlertService(
        ble_client=ble_client,
        mapper=Mock(commands_for_active_alerts=lambda alerts: []),
        alert_state_repository=None,
    )

    with pytest.raises(RuntimeError, match="requires an AlertStateRepository"):
        await service.sync_room_alerts(room_id="01")


@pytest.mark.asyncio
async def test_sync_room_alerts_delegates_to_load_active_alerts_and_sync(
    alert_service, ble_client, alert_state_repo, active_alert
):
    room_id = "01"
    alert1 = active_alert(room_id=room_id, warning_type=WarningType.TEMPERATURE, end_time=None)
    alert2 = active_alert(
        room_id=room_id,
        warning_type=WarningType.HUMIDITY,
        end_time=datetime(2026, 5, 22, 1, 0, 0, tzinfo=timezone.utc),
    )

    def _get_alert(r_id, w_type):
        if r_id == room_id and w_type == WarningType.TEMPERATURE:
            return alert1
        if r_id == room_id and w_type == WarningType.HUMIDITY:
            return alert2
        return None

    alert_state_repo.get_alert = Mock(side_effect=_get_alert)
    alert_service.mapper.commands_for_active_alerts = Mock(return_value=["CMD_ROOM_ALERT_01"])

    result = await alert_service.sync_room_alerts(room_id=room_id)

    assert alert_state_repo.get_alert.call_args_list == [
        call(room_id, WarningType.TEMPERATURE),
        call(room_id, WarningType.HUMIDITY),
        call(room_id, WarningType.AIR_QUALITY),
    ]
    alert_service.mapper.commands_for_active_alerts.assert_called_once_with([alert1])
    assert result == ["CMD_ROOM_ALERT_01"]
    ble_client.send_command.assert_awaited_once_with("CMD_ROOM_ALERT_01")


@pytest.mark.asyncio
async def test_send_test_sends_correct_command(alert_service, ble_client):
    alert_service.mapper.command_for_test = Mock(return_value="CMD_TEST")

    await alert_service.send_test()

    alert_service.mapper.command_for_test.assert_called_once_with()
    ble_client.send_command.assert_awaited_once_with("CMD_TEST")


@pytest.mark.asyncio
async def test_send_webapp_disconnected_sends_correct_command(alert_service, ble_client):
    alert_service.mapper.command_for_webapp_disconnected = Mock(return_value="CMD_DISCONNECTED")

    await alert_service.send_webapp_disconnected()

    alert_service.mapper.command_for_webapp_disconnected.assert_called_once_with()
    ble_client.send_command.assert_awaited_once_with("CMD_DISCONNECTED")


@pytest.mark.asyncio
async def test_send_frontend_message_sends_command_and_returns_true(alert_service, ble_client):
    alert_service.mapper.command_for_frontend_message = Mock(return_value="CMD_FRONT_hello")

    result = await alert_service.send_frontend_message("hello")

    assert result is True
    alert_service.mapper.command_for_frontend_message.assert_called_once_with("hello")
    ble_client.send_command.assert_awaited_once_with("CMD_FRONT_hello")


@pytest.mark.asyncio
async def test_send_frontend_message_returns_false_when_mapper_returns_none(alert_service, ble_client):
    alert_service.mapper.command_for_frontend_message = Mock(return_value=None)

    result = await alert_service.send_frontend_message("none")

    assert result is False
    alert_service.mapper.command_for_frontend_message.assert_called_once_with("none")
    ble_client.send_command.assert_not_awaited()


@pytest.mark.asyncio
async def test_reset_all_sends_reset_command(alert_service, ble_client):
    alert_service.mapper.command_for_reset_all = Mock(return_value="CMD_RESET_ALL")

    await alert_service.reset_all()

    alert_service.mapper.command_for_reset_all.assert_called_once_with()
    ble_client.send_command.assert_awaited_once_with("CMD_RESET_ALL")


def test__load_active_alerts_for_room_ignores_ended_alerts_and_uses_correct_types(
    alert_service, alert_state_repo, active_alert
):
    room_id = "01"
    alert1 = active_alert(room_id=room_id, warning_type=WarningType.TEMPERATURE, end_time=None)
    alert3 = active_alert(room_id=room_id, warning_type=WarningType.HUMIDITY, end_time=None)
    alert5 = active_alert(room_id=room_id, warning_type=WarningType.AIR_QUALITY, end_time=None)

    ended_at = datetime(2026, 5, 22, 2, 0, 0, tzinfo=timezone.utc)
    alert2 = active_alert(room_id=room_id, warning_type=WarningType.TEMPERATURE, end_time=ended_at)
    alert4 = active_alert(room_id=room_id, warning_type=WarningType.HUMIDITY, end_time=ended_at)
    alert6 = active_alert(room_id=room_id, warning_type=WarningType.AIR_QUALITY, end_time=ended_at)

    temp_calls = iter([alert1, alert2])
    hum_calls = iter([alert3, alert4])
    air_calls = iter([alert5, alert6])

    def _get_alert(r_id, w_type):
        if r_id != room_id:
            return None
        if w_type == WarningType.TEMPERATURE:
            return next(temp_calls, None)
        if w_type == WarningType.HUMIDITY:
            return next(hum_calls, None)
        if w_type == WarningType.AIR_QUALITY:
            return next(air_calls, None)
        return None

    alert_state_repo.get_alert = Mock(side_effect=_get_alert)
    alert_service.alert_state_repository = alert_state_repo

    result = alert_service._load_active_alerts_for_room(room_id)

    assert result == [alert1, alert3, alert5]


def test__load_active_alerts_for_room_requires_repo_not_none():
    alert_service = ArduinoAlertService(
        ble_client=Mock(),
        mapper=Mock(),
        alert_state_repository=None,
    )

    with pytest.raises((AssertionError, RuntimeError, AttributeError)):
        alert_service._load_active_alerts_for_room("01")


def test_ctor_uses_default_mapper_when_none_given():
    ble_client = Mock()
    ble_client.send_command = AsyncMock()
    service = ArduinoAlertService(
        ble_client=ble_client,
        mapper=None,
    )

    assert service.mapper is not None
    assert service.mapper.__class__.__name__ == "CommandBuilder"


def test_ctor_uses_given_mapper_and_alert_state_repo():
    ble_client = Mock()
    ble_client.send_command = AsyncMock()
    mapper = Mock()
    repo = Mock()

    service = ArduinoAlertService(
        ble_client=ble_client,
        mapper=mapper,
        alert_state_repository=repo,
    )

    assert service.mapper is mapper
    assert service.alert_state_repository is repo


@pytest.mark.asyncio
async def test_sync_room_alerts_uses_custom_mapper_commands(
    ble_client,
    alert_state_repo,
    stub_mapper,
    active_alert,
):
    room_id = "01"
    alert1 = active_alert(room_id=room_id, warning_type=WarningType.TEMPERATURE, end_time=None)

    def _get_alert(r_id, w_type):
        if r_id == room_id and w_type == WarningType.TEMPERATURE:
            return alert1
        return None

    alert_state_repo.get_alert = Mock(side_effect=_get_alert)
    service = ArduinoAlertService(
        ble_client=ble_client,
        mapper=stub_mapper,
        alert_state_repository=alert_state_repo,
    )

    result = await service.sync_room_alerts(room_id)
    assert result == ["STUB_ALERT_0"]
    ble_client.send_command.assert_awaited_once_with("STUB_ALERT_0")