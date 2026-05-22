# tests/adapters/ble/test_arduino_alert_service.py

from __future__ import annotations

from unittest.mock import ANY, AsyncMock, Mock, patch, call

import pytest

from main.rpi.app.adapters.ble.command_builder import CommandBuilder
from main.rpi.app.adapters.ble.ble_client import BleClimateClient
from main.rpi.app.services.alerts.arduino_alert_service import ArduinoAlertService
from app.domain.models import ActiveAlert, WarningType


class CommandBuilderStub:
    """Für Testfälle mit anderem Mapper."""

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
    # get_alert(room_id, warning_type) → alert or None
    repo.get_alert = Mock()
    return repo


@pytest.fixture
def active_alert():
    def _make(
        room_id="01",
        warning_type: WarningType = WarningType.TEMPERATURE,
        end_time=None,
    ) -> ActiveAlert:
        return ActiveAlert(
            id="alert-1",
            room_id=room_id,
            warning_type=warning_type,
            start_time="2026-05-22T00:00:00Z",
            end_time=end_time,
            created_at="2026-05-22T00:00:00Z",
            updated_at="2026-05-22T00:00:00Z",
        )

    return _make


@pytest.fixture
def alert_service(ble_client, default_mapper, alert_state_repo):
    return ArduinoAlertService(
        ble_client=ble_client,
        mapper=default_mapper,
        alert_state_repository=alert_state_repo,
    )


# -------------------------
# sync_active_alerts
# -------------------------


@pytest.mark.asyncio
async def test_sync_active_alerts_empty_list(
    alert_service,
    ble_client,
    caplog,
):
    result = await alert_service.sync_active_alerts([])
    assert result == []
    ble_client.send_command.assert_not_awaited()
    assert caplog.text == ""


@pytest.mark.asyncio
async def test_sync_active_alerts_sends_all_commands(
    alert_service,
    ble_client,
    active_alert,
    caplog,
):
    alert1 = active_alert(room_id="01", warning_type=WarningType.TEMPERATURE, end_time=None)
    alert2 = active_alert(
        room_id="01", warning_type=WarningType.HUMIDITY, end_time="2026-05-22T01:00:00Z"
    )
    alert3 = active_alert(room_id="01", warning_type=WarningType.AIR_QUALITY, end_time=None)

    # mapper liefert drei Befehle
    with patch(
        "main.rpi.app.adapters.ble.arduino_alert_service.CommandBuilder.commands_for_active_alerts",
        return_value=["CMD_ALERT_0", "CMD_ALERT_1", "CMD_ALERT_2"],
    ) as mapper_cmd:
        result = await alert_service.sync_active_alerts([alert1, alert2, alert3])

    assert result == ["CMD_ALERT_0", "CMD_ALERT_1", "CMD_ALERT_2"]
    mapper_cmd.assert_called_once_with([alert1, alert2, alert3])
    assert ble_client.send_command.await_count == 3
    ble_client.send_command.assert_has_awaits([call("CMD_ALERT_0"), call("CMD_ALERT_1"), call("CMD_ALERT_2")])

    logs = caplog.get_records("call")
    assert len(logs) == 3
    assert any("Sent Arduino alert command: CMD_ALERT_0" in r.message for r in logs)
    assert any("Sent Arduino alert command: CMD_ALERT_1" in r.message for r in logs)
    assert any("Sent Arduino alert command: CMD_ALERT_2" in r.message for r in logs)


@pytest.mark.asyncio
async def test_sync_active_alerts_ble_error_logs_and_rethrows(
    alert_service,
    ble_client,
    active_alert,
    caplog,
):
    alert1 = active_alert(end_time=None)
    ble_client.send_command = AsyncMock(side_effect=RuntimeError("BLE timeout"))

    with patch(
        "main.rpi.app.adapters.ble.arduino_alert_service.CommandBuilder.commands_for_active_alerts",
        return_value=["CMD_ALERT_0"],
    ):
        with pytest.raises(RuntimeError, match="BLE timeout"):
            await alert_service.sync_active_alerts([alert1])

    logs = caplog.get_records("call")
    assert any("Sent Arduino alert command: CMD_ALERT_0" in r.message for r in logs)
    ble_client.send_command.assert_awaited_once_with("CMD_ALERT_0")


# -------------------------
# sync_room_alerts
# -------------------------


@pytest.mark.asyncio
async def test_sync_room_alerts_raises_when_no_repo():
    ble_client = Mock()
    ble_client.send_command = AsyncMock()
    service = ArduinoAlertService(
        ble_client=ble_client,
        mapper=Mock(commands_for_active_alerts=lambda alerts: []),
    )

    with pytest.raises(RuntimeError, match="requires an AlertStateRepository"):
        await service.sync_room_alerts(room_id="01")


@pytest.mark.asyncio
async def test_sync_room_alerts_delegates_to_load_active_alerts_and_sync(
    alert_service,
    ble_client,
    alert_state_repo,
    active_alert,
    caplog,
):
    room_id = "01"
    alert1 = active_alert(room_id=room_id, warning_type=WarningType.TEMPERATURE, end_time=None)
    alert2 = active_alert(
        room_id=room_id, warning_type=WarningType.HUMIDITY, end_time="2026-05-22T01:00:00Z"
    )

    # Mock der Repo
    def _get_alert(r_id, w_type):
        if r_id == room_id and w_type == WarningType.TEMPERATURE:
            return alert1
        if r_id == room_id and w_type == WarningType.HUMIDITY:
            return alert2
        return None

    alert_state_repo.get_alert = Mock(side_effect=_get_alert)

    # Mock mapper
    with patch(
        "main.rpi.app.adapters.ble.arduino_alert_service.CommandBuilder.commands_for_active_alerts",
        return_value=["CMD_ROOM_ALERT_01"],
    ) as mapper_cmd:
        result = await alert_service.sync_room_alerts(room_id=room_id)

    # `_load_active_alerts_for_room` sollte nur TEMPERATURE zurückgeben (end_time=None)
    assert alert_state_repo.get_alert.call_args_list == [
        call(room_id, WarningType.TEMPERATURE),
        call(room_id, WarningType.HUMIDITY),
        call(room_id, WarningType.AIR_QUALITY),
    ]
    mapper_cmd.assert_called_once_with([alert1])  # nur aktive Alert
    assert result == ["CMD_ROOM_ALERT_01"]

    ble_client.send_command.assert_awaited_once_with("CMD_ROOM_ALERT_01")
    assert any(
        "Sent Arduino alert command: CMD_ROOM_ALERT_01" in r.message
        for r in caplog.get_records("call")
    )


# -------------------------
# Test‑ und Disconnect‑Befehle
# -------------------------


@pytest.mark.asyncio
async def test_send_test_sends_correct_command(
    alert_service,
    ble_client,
    default_mapper,
    caplog,
):
    with patch(
        "main.rpi.app.adapters.ble.arduino_alert_service.CommandBuilder.command_for_test",
        return_value="CMD_TEST",
    ) as cmd_for_test:
        await alert_service.send_test()

    cmd_for_test.assert_called_once()
    ble_client.send_command.assert_awaited_once_with("CMD_TEST")
    assert any("Sent Arduino test command" in r.message for r in caplog.get_records("call"))


@pytest.mark.asyncio
async def test_send_webapp_disconnected_sends_correct_command(
    alert_service,
    ble_client,
    default_mapper,
    caplog,
):
    with patch(
        "main.rpi.app.adapters.ble.arduino_alert_service.CommandBuilder.command_for_webapp_disconnected",
        return_value="CMD_DISCONNECTED",
    ) as cmd_for_disconnected:
        await alert_service.send_webapp_disconnected()

    cmd_for_disconnected.assert_called_once()
    ble_client.send_command.assert_awaited_once_with("CMD_DISCONNECTED")
    assert any(
        "Sent Arduino webapp disconnected command" in r.message
        for r in caplog.get_records("call")
    )


# -------------------------
# send_frontend_message
# -------------------------


@pytest.mark.asyncio
async def test_send_frontend_message_sends_command_and_returns_true(
    alert_service,
    ble_client,
    default_mapper,
    caplog,
):
    with patch(
        "main.rpi.app.adapters.ble.arduino_alert_service.CommandBuilder.command_for_frontend_message",
        return_value="CMD_FRONT_hello",
    ) as cmd_for_msg:
        result = await alert_service.send_frontend_message("hello")

    assert result is True
    cmd_for_msg.assert_called_once_with("hello")
    ble_client.send_command.assert_awaited_once_with("CMD_FRONT_hello")
    assert any(
        "Sent Arduino frontend message: CMD_FRONT_hello" in r.message
        for r in caplog.get_records("call")
    )


@pytest.mark.asyncio
async def test_send_frontend_message_returns_false_when_mapper_returns_none(
    alert_service,
    ble_client,
    default_mapper,
    caplog,
):
    with patch(
        "main.rpi.app.adapters.ble.arduino_alert_service.CommandBuilder.command_for_frontend_message",
        return_value=None,
    ) as cmd_for_msg:
        result = await alert_service.send_frontend_message("none")

    assert result is False
    cmd_for_msg.assert_called_once_with("none")
    ble_client.send_command.assert_not_awaited()
    assert caplog.text == ""


# -------------------------
# reset_all
# -------------------------


@pytest.mark.asyncio
async def test_reset_all_sends_reset_command(
    alert_service,
    ble_client,
    default_mapper,
    caplog,
):
    with patch(
        "main.rpi.app.adapters.ble.arduino_alert_service.CommandBuilder.command_for_reset_all",
        return_value="CMD_RESET_ALL",
    ) as cmd_for_reset:
        await alert_service.reset_all()

    cmd_for_reset.assert_called_once()
    ble_client.send_command.assert_awaited_once_with("CMD_RESET_ALL")
    assert any(
        "Sent Arduino reset-all command" in r.message
        for r in caplog.get_records("call")
    )


# -------------------------
# _load_active_alerts_for_room (private)
# -------------------------


def test__load_active_alerts_for_room_ignores_ended_alerts_and_uses_correct_types(
    alert_service, alert_state_repo, active_alert
):
    room_id = "01"
    alert1 = active_alert(room_id=room_id, warning_type=WarningType.TEMPERATURE, end_time=None)
    alert2 = active_alert(room_id=room_id, warning_type=WarningType.TEMPERATURE, end_time="ended")
    alert3 = active_alert(room_id=room_id, warning_type=WarningType.HUMIDITY, end_time=None)
    alert4 = active_alert(room_id=room_id, warning_type=WarningType.HUMIDITY, end_time="ended")
    alert5 = active_alert(room_id=room_id, warning_type=WarningType.AIR_QUALITY, end_time=None)
    alert6 = active_alert(room_id=room_id, warning_type=WarningType.AIR_QUALITY, end_time="ended")

    def _get_alert(r_id, w_type):
        if r_id != room_id:
            return None
        if w_type == WarningType.TEMPERATURE and alert1.end_time is None:
            return alert1
        if w_type == WarningType.TEMPERATURE and alert2.end_time == "ended":
            return alert2
        if w_type == WarningType.HUMIDITY and alert3.end_time is None:
            return alert3
        if w_type == WarningType.HUMIDITY and alert4.end_time == "ended":
            return alert4
        if w_type == WarningType.AIR_QUALITY and alert5.end_time is None:
            return alert5
        if w_type == WarningType.AIR_QUALITY and alert6.end_time == "ended":
            return alert6
        return None

    alert_state_repo.get_alert = Mock(side_effect=_get_alert)

    # Setzen der Repo im Service, damit der Private‑Test greift
    alert_service.alert_state_repository = alert_state_repo

    result = alert_service._load_active_alerts_for_room(room_id)

    assert len(result) == 3
    assert result[0] == alert1
    assert result[1] == alert3
    assert result[2] == alert5
    assert result == [
        alert
        for (w_type, alert) in [
            (WarningType.TEMPERATURE, alert1),
            (WarningType.HUMIDITY, alert3),
            (WarningType.AIR_QUALITY, alert5),
        ]
        if alert is not None and alert.end_time is None
    ]


def test__load_active_alerts_for_room_requires_repo_not_none():
    alert_service = ArduinoAlertService(
        ble_client=Mock(),
        mapper=Mock(),
        alert_state_repository=None,
    )

    # Mock die Repo direkt, weil sie sonst None ist
    alert_service.alert_state_repository = Mock()

    with patch(
        "main.rpi.app.adapters.ble.arduino_alert_service.AlertStateRepository",
        alert_service.alert_state_repository,
    ):
        with pytest.raises(AssertionError):
            alert_service._load_active_alerts_for_room("01")


# -------------------------
# __init__ & alternative Mapper
# -------------------------


def test_ctor_uses_default_mapper_when_none_given():
    ble_client = Mock()
    ble_client.send_command = AsyncMock()
    service = ArduinoAlertService(
        ble_client=ble_client,
        mapper=None,
    )

    assert isinstance(service.mapper, CommandBuilder)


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

    # Setze Repo
    alert_state_repo.get_alert = Mock(return_value=alert1)
    service = ArduinoAlertService(
        ble_client=ble_client,
        mapper=stub_mapper,
        alert_state_repository=alert_state_repo,
    )

    result = await service.sync_room_alerts(room_id)
    assert result == ["STUB_ALERT_0"]

    ble_client.send_command.assert_awaited_once_with("STUB_ALERT_0")