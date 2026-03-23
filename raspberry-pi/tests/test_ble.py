import pytest
import asyncio
from unittest.mock import AsyncMock, MagicMock, patch
from src.ble_client import ArduinoSensorStation, scan_for_arduino
from src.dtos import SensorMeasurement

@pytest.mark.asyncio
@patch('src.ble_client.BleakClient')
async def test_ble_station_connect_success(mock_bleak, mocker):
    mock_client = AsyncMock()
    mock_client.connect.return_value = None
    mock_client.is_connected = True
    mock_bleak.return_value = mock_client

    station = ArduinoSensorStation("AA:BB:CC:DD:EE:FF")
    success = await station.connect()
    assert success is True

@pytest.mark.asyncio
async def test_ble_station_read_sensors(mocker):
    """Testet Sensor-Read mit gefakten Daten"""
    mock_client = AsyncMock()
    mock_client.is_connected = True
    mock_client.read_gatt_char.return_value = b"23.5"  # Fake Temp als Bytes

    mocker.patch('src.ble_client.BleakClient', return_value=mock_client)

    station = ArduinoSensorStation("AA:BB:CC:DD:EE:FF")
    await station.connect()

    meas = await station.read_sensors()

    assert meas is not None
    assert meas.station_id == "DD:EE:FF"  # Letzte 8 Zeichen
    assert meas.temperature == 23.5
    await station.disconnect()

@pytest.mark.asyncio
async def test_ble_station_read_fails_gracefully(mocker):
    """Testet Error Handling (wichtig für Demo!)"""
    mock_client = AsyncMock()
    mock_client.is_connected = False

    mocker.patch('src.ble_client.BleakClient', return_value=mock_client)

    station = ArduinoSensorStation("AA:BB:CC:DD:EE:FF")
    meas = await station.read_sensors()

    assert meas is None  # Graceful fail

@pytest.mark.asyncio
class TestFullBLEFlow:
    """Integration Test: Scan → Connect → Read → Disconnect"""

    @pytest.mark.asyncio
    async def test_full_flow(self, mocker):
        mock_client = AsyncMock()
        mock_client.connect.return_value = True
        mock_client.is_connected = True
        mock_client.read_gatt_char.return_value = b"24.0"

        mocker.patch('src.ble_client.BleakClient', return_value=mock_client)
        mocker.patch('src.ble_client.scan_for_arduino', return_value="AA:BB:CC:DD:EE:FF")

        station = ArduinoSensorStation("AA:BB:CC:DD:EE:FF")
        success = await station.connect()
        meas = await station.read_sensors()
        await station.disconnect()

        assert success is True
        assert meas.temperature == 24.0
