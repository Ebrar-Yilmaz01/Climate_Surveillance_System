# tests/adapters/ble/test_arduino_hint_service.py

from __future__ import annotations

from unittest.mock import AsyncMock, Mock, call

import pytest

from app.adapters.ble.ble_client import BleClimateClient
from app.services.arduino_hint_service import ArduinoHintService
from app.domain.models import HintMessage


@pytest.fixture
def ble_client():
    client = Mock(spec=BleClimateClient)
    client.send_hint_message = AsyncMock()
    return client


@pytest.fixture
def hint_service(ble_client):
    return ArduinoHintService(ble_client=ble_client)


@pytest.fixture
def hint_message():
    return HintMessage(
        sensor_id=123,
        room_id=456,
        code="TEST",
        text="hello",
    )


@pytest.mark.asyncio
async def test_send_hint_logs_correct_fields(
    hint_service,
    hint_message,
    ble_client,
    caplog,
):
    ble_client.send_hint_message.return_value = True

    with caplog.at_level("INFO"):
        result = await hint_service.send_hint(hint_message)

    assert result is True
    assert len(caplog.records) == 1
    record = caplog.records[0]
    assert record.levelname == "INFO"
    assert "Sending hint to Arduino" in record.message
    assert "sensor_id=123" in record.message
    assert "room_id=456" in record.message
    assert "code=TEST" in record.message
    ble_client.send_hint_message.assert_awaited_once_with("hello")


@pytest.mark.asyncio
async def test_send_hint_returns_true_when_ble_succeeds(
    hint_service,
    hint_message,
    ble_client,
):
    ble_client.send_hint_message = AsyncMock(return_value=True)

    result = await hint_service.send_hint(hint_message)

    assert result is True
    ble_client.send_hint_message.assert_awaited_once_with(hint_message.text)


@pytest.mark.asyncio
async def test_send_hint_returns_false_when_ble_returns_false(
    hint_service,
    hint_message,
    ble_client,
):
    ble_client.send_hint_message = AsyncMock(return_value=False)

    result = await hint_service.send_hint(hint_message)

    assert result is False
    ble_client.send_hint_message.assert_awaited_once_with(hint_message.text)


@pytest.mark.asyncio
async def test_send_hint_exception_propagation(
    hint_service,
    hint_message,
    ble_client,
    caplog,
):
    ble_client.send_hint_message = AsyncMock(side_effect=RuntimeError("BLE failed"))

    with caplog.at_level("ERROR"):
        with pytest.raises(RuntimeError, match="BLE failed"):
            await hint_service.send_hint(hint_message)

    assert any("Sending hint to Arduino" in r.message for r in caplog.records)
    ble_client.send_hint_message.assert_awaited_once_with(hint_message.text)


@pytest.mark.asyncio
async def test_send_hint_with_different_hint_text(
    hint_service,
    hint_message,
    ble_client,
):
    hint_message.text = "new_text"
    ble_client.send_hint_message = AsyncMock(return_value=True)

    result = await hint_service.send_hint(hint_message)

    assert result is True
    ble_client.send_hint_message.assert_awaited_once_with("new_text")