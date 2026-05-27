# tests/app/adapters/http/test_backend_client.py
from __future__ import annotations

from datetime import datetime
from unittest.mock import Mock

import pytest
import requests

from app.adapters.http.backend_client import BackendClient
from app.adapters.http.dto.alert_dto import AlertReportDTO
from app.adapters.http.dto.config_dto import RaspberryConfigDTO
from app.adapters.http.dto.occupancy_dto import RoomOccupancyDTO
from app.adapters.http.dto.registration_dto import RaspberryRegistrationDTO
from app.adapters.http.dto.threshold_dto import ThresholdConfigDTO
from main.rpi.app.adapters.http.dto.measurement_dto import SensorMeasurementDTO


def make_response(
    *,
    status_code: int = 200,
    json_data=None,
    content: bytes = b'{"ok": true}',
    raise_for_status_side_effect=None,
) -> Mock:
    response = Mock()
    response.status_code = status_code
    response.content = content
    response.json.return_value = json_data
    response.raise_for_status = Mock()
    if raise_for_status_side_effect is not None:
        response.raise_for_status.side_effect = raise_for_status_side_effect
    return response


@pytest.fixture
def client() -> BackendClient:
    return BackendClient(
        base_url="http://backend.local",
        device_id="pi-001",
        timeout_seconds=5.0,
    )


def test_get_calls_session_with_expected_url_and_params(client: BackendClient) -> None:
    response = make_response(json_data={"ok": True})
    client.session.get = Mock(return_value=response)

    result = client._get("/test/path", params={"raspberryId": 1})

    assert result is response
    client.session.get.assert_called_once_with(
        "http://backend.local/test/path",
        params={"raspberryId": 1},
        timeout=(client.connect_timeout_seconds, client.read_timeout_seconds),
    )
    response.raise_for_status.assert_called_once()


def test_get_raises_request_exception(client: BackendClient) -> None:
    client.session.get = Mock(side_effect=requests.RequestException("boom"))

    with pytest.raises(requests.RequestException):
        client._get("/test/path", params={"raspberryId": 1})


def test_post_calls_session_with_expected_url_and_payload(client: BackendClient) -> None:
    response = make_response(json_data={"ok": True})
    client.session.post = Mock(return_value=response)

    result = client._post("/test/path", payload={"foo": "bar"})

    assert result is response
    client.session.post.assert_called_once_with(
        "http://backend.local/test/path",
        json={"foo": "bar"},
        timeout=(client.connect_timeout_seconds, client.read_timeout_seconds),
    )
    response.raise_for_status.assert_called_once()


def test_post_raises_request_exception(client: BackendClient) -> None:
    client.session.post = Mock(side_effect=requests.RequestException("boom"))

    with pytest.raises(requests.RequestException):
        client._post("/test/path", payload={"foo": "bar"})


@pytest.mark.asyncio
async def test_register_raspberry_posts_and_parses_response(client: BackendClient) -> None:
    dto = RaspberryRegistrationDTO(device_id="pi-001", room_id=101)
    response = make_response(
        json_data={
            "raspberryId": 1,
            "config": {"roomId": 101},
        }
    )
    client._post = Mock(return_value=response)

    result = await client.register_raspberry(dto)

    client._post.assert_called_once_with(
        "/api/raspberry/register",
        {"deviceId": "pi-001", "roomId": 101},
    )
    assert result.raspberry_id == 1
    assert result.config == {"roomId": 101}


@pytest.mark.asyncio
async def test_upload_measurements_returns_empty_list_on_empty_response_content(
    client: BackendClient,
) -> None:
    measurement = SensorMeasurementDTO(
        sensor_station_id="ClimateStation",
        room_id=101,
        temperature=26.8,
        humidity=44.8,
        air_quality=127141,
        timestamp=datetime(2026, 5, 24, 20, 30, 0),
    )
    response = make_response(json_data=None, content=b"")
    client._post = Mock(return_value=response)

    result = await client.upload_measurements(1, [measurement])

    assert result == []
    client._post.assert_called_once()
    path, payload = client._post.call_args.args
    assert path == "/api/raspberry/sensordata"
    assert payload["raspberryId"] == 1
    assert len(payload["measurements"]) == 1
    assert payload["measurements"][0]["sensorStationId"] == "ClimateStation"


@pytest.mark.asyncio
async def test_upload_measurements_returns_uploaded_ids_as_ints(
    client: BackendClient,
) -> None:
    measurement = SensorMeasurementDTO(
        sensor_station_id="ClimateStation",
        room_id=101,
        temperature=26.8,
        humidity=44.8,
        air_quality=127141,
        timestamp=datetime(2026, 5, 24, 20, 30, 0),
    )
    response = make_response(
        json_data={"uploaded_ids": ["42", 43, "44"]},
        content=b'{"uploaded_ids":[42,43,44]}',
    )
    client._post = Mock(return_value=response)

    result = await client.upload_measurements(1, [measurement])

    assert result == [42, 43, 44]


@pytest.mark.asyncio
async def test_fetch_config_calls_get_and_returns_raspberry_config_dto(
    client: BackendClient,
) -> None:
    response = make_response(
        json_data={
            "roomId": 101,
            "thresholds": {
                "roomId": 101,
                "temperatureMax": 28.5,
                "temperatureMin": 18.0,
                "humidityMax": 60.0,
                "humidityMin": 30.0,
                "airQualityMax": 1200,
                "airQualityMin": 300,
            },
            "occupancy": {
                "roomId": 101,
                "minOccupancyRequired": 2,
                "currentOccupancy": 3,
                "privacyActive": True,
            },
            "sensorStations": [],
            "measurementInterval": 30,
            "uploadInterval": 60,
            "privacyMode": True,
        }
    )
    client._get = Mock(return_value=response)

    result = await client.fetch_config("1")

    client._get.assert_called_once_with(
        "/raspberry/api/config",
        params={"raspberryId": "1"},
    )
    assert isinstance(result, RaspberryConfigDTO)
    assert result.room_id == 101
    assert result.thresholds is not None
    assert result.occupancy is not None
    assert result.measurement_interval == 30


@pytest.mark.asyncio
async def test_fetch_thresholds_calls_get_and_maps_list(
    client: BackendClient,
) -> None:
    response = make_response(
        json_data=[
            {
                "roomId": 101,
                "temperatureMax": 28.5,
                "temperatureMin": 18.0,
                "humidityMax": 60.0,
                "humidityMin": 30.0,
                "airQualityMax": 1200,
                "airQualityMin": 300,
            }
        ]
    )
    client._get = Mock(return_value=response)

    result = await client.fetch_thresholds("1")

    client._get.assert_called_once_with(
        "/raspberry/api/thresholds",
        params={"raspberryId": "1"},
    )
    assert len(result) == 1
    assert isinstance(result[0], ThresholdConfigDTO)
    assert result[0].room_id == 101
    assert result[0].air_quality_min == 300


@pytest.mark.asyncio
async def test_fetch_occupancies_calls_get_and_maps_list(
    client: BackendClient,
) -> None:
    response = make_response(
        json_data=[
            {
                "roomId": 101,
                "minOccupancyRequired": 2,
                "currentOccupancy": 3,
                "privacyActive": True,
            }
        ]
    )
    client._get = Mock(return_value=response)

    result = await client.fetch_occupancies("1")

    client._get.assert_called_once_with(
        "/raspberry/api/occupancy",
        params={"raspberryId": "1"},
    )
    assert len(result) == 1
    assert isinstance(result[0], RoomOccupancyDTO)
    assert result[0].room_id == 101
    assert result[0].privacy_active is True


@pytest.mark.asyncio
async def test_fetch_sensor_station_assignments_calls_get_and_maps_list(
    client: BackendClient,
) -> None:
    response = make_response(
        json_data=[
            {
                "sensorStationId": "ClimateStation",
                "roomId": 101,
                "raspberryId": 1,
                "name": "Station A",
                "status": "ACTIVE",
            }
        ]
    )
    client._get = Mock(return_value=response)

    result = await client.fetch_sensor_station_assignments("1")

    client._get.assert_called_once_with(
        "/raspberry/api/sensor-stations",
        params={"raspberryId": "1"},
    )
    assert len(result) == 1
    assert result[0].sensor_station_id == "ClimateStation"
    assert result[0].room_id == 101


@pytest.mark.asyncio
async def test_send_alert_posts_payload(client: BackendClient) -> None:
    alert_dto = AlertReportDTO(
        room_id=101,
        message="Too hot",
        measurement_type="TEMPERATURE",
        threshold=25.0,
        actual_value=27.3,
        severity="HIGH",
        start_time=datetime(2026, 5, 24, 20, 30, 0),
        end_time=None,
    )
    client._post = Mock(return_value=make_response(json_data=None))

    await client.send_alert(alert_dto)

    client._post.assert_called_once_with(
        "/api/raspberry/alerts",
        alert_dto.to_dict(),
    )


@pytest.mark.asyncio
async def test_send_heartbeat_returns_none_when_response_has_no_content(
    client: BackendClient,
) -> None:
    response = make_response(json_data=None, content=b"")
    client._post = Mock(return_value=response)

    result = await client.send_heartbeat(
        raspberry_id=1,
        status="ONLINE",
        connected_sensors=1,
    )

    assert result is None
    client._post.assert_called_once()
    path, payload = client._post.call_args.args
    assert path == "/api/raspberry/heartbeat"
    assert payload["raspberryId"] == 1
    assert payload["status"] == "ONLINE"
    assert payload["connectedSensors"] == 1
    assert "timestamp" in payload


@pytest.mark.asyncio
async def test_send_heartbeat_returns_none_when_response_json_is_empty(
    client: BackendClient,
) -> None:
    response = make_response(json_data={}, content=b"{}")
    client._post = Mock(return_value=response)

    result = await client.send_heartbeat(
        raspberry_id=1,
        status="DEGRADED",
        connected_sensors=0,
    )

    assert result is None


@pytest.mark.asyncio
async def test_send_heartbeat_returns_config_dto_when_response_contains_config(
    client: BackendClient,
) -> None:
    response = make_response(
        json_data={
            "roomId": 101,
            "thresholds": {
                "roomId": 101,
                "temperatureMax": 28.5,
                "temperatureMin": 18.0,
                "humidityMax": 60.0,
                "humidityMin": 30.0,
                "airQualityMax": 1200,
                "airQualityMin": 300,
            },
            "occupancy": {
                "roomId": 101,
                "minOccupancyRequired": 2,
                "currentOccupancy": 3,
                "privacyActive": True,
            },
            "sensorStations": [
                {
                    "sensorStationId": "ClimateStation",
                    "roomId": 101,
                    "raspberryId": 1,
                    "name": "Station A",
                    "status": "ACTIVE",
                }
            ],
            "measurementInterval": 30,
            "uploadInterval": 60,
            "privacyMode": True,
        },
        content=b'{"roomId":101}',
    )
    client._post = Mock(return_value=response)

    result = await client.send_heartbeat(
        raspberry_id=1,
        status="ONLINE",
        connected_sensors=1,
    )

    assert isinstance(result, RaspberryConfigDTO)
    assert result.room_id == 101
    assert result.thresholds is not None
    assert result.thresholds.room_id == 101
    assert result.occupancy is not None
    assert result.occupancy.room_id == 101
    assert len(result.sensor_stations) == 1
    assert result.sensor_stations[0].sensor_station_id == "ClimateStation"


@pytest.mark.asyncio
async def test_send_heartbeat_omits_connected_sensors_when_none(
    client: BackendClient,
) -> None:
    response = make_response(json_data=None, content=b"")
    client._post = Mock(return_value=response)

    await client.send_heartbeat(
        raspberry_id=1,
        status="ONLINE",
        connected_sensors=None,
    )

    path, payload = client._post.call_args.args
    assert path == "/api/raspberry/heartbeat"
    assert payload["raspberryId"] == 1
    assert payload["status"] == "ONLINE"
    assert "connectedSensors" not in payload
    assert "timestamp" in payload