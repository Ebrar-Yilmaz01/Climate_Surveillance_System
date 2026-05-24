# tests/unit/adapters/http/dto/test_dto.py
from __future__ import annotations

from datetime import datetime

from app.adapters.http.dto.alert_dto import AlertReportDTO
from app.adapters.http.dto.config_dto import (
    RaspberryConfigDTO,
    SensorStationAssignmentDTO as ConfigSensorStationAssignmentDTO,
)
from app.adapters.http.dto.heartbeat_dto import HeartbeatDTO
from app.adapters.http.dto.occupancy_dto import RoomOccupancyDTO
from app.adapters.http.dto.registration_dto import RaspberryRegistrationDTO, RegistrationResponseDTO
from main.rpi.app.adapters.http.dto.measurement_dto import SensorDataBatchDTO, SensorMeasurementDTO
from app.adapters.http.dto.sensor_station_assignment_dto import (
    SensorStationAssignmentDTO as AssignmentDTO,
)
from app.adapters.http.dto.threshold_dto import ThresholdConfigDTO


def test_alert_report_dto_to_dict_serializes_datetimes() -> None:
    start = datetime(2026, 5, 24, 20, 0, 0)
    end = datetime(2026, 5, 24, 20, 5, 0)

    dto = AlertReportDTO(
        room_id=101,
        message="Too hot",
        measurement_type="TEMPERATURE",
        threshold=25.0,
        actual_value=27.3,
        severity="HIGH",
        start_time=start,
        end_time=end,
        tip_id=1,
        tip_text="Open a window",
    )

    assert dto.to_dict() == {
        "roomId": 101,
        "message": "Too hot",
        "measurementType": "TEMPERATURE",
        "threshold": 25.0,
        "actualValue": 27.3,
        "severity": "HIGH",
        "startTime": start.isoformat(),
        "endTime": end.isoformat(),
        "tipId": 1,
        "tipText": "Open a window",
    }


def test_sensor_station_assignment_config_dto_from_dict_and_to_dict() -> None:
    data = {
        "sensorStationId": "ClimateStation",
        "roomId": 101,
        "raspberryId": 1,
        "name": "Station A",
        "status": "ACTIVE",
    }

    dto = ConfigSensorStationAssignmentDTO.from_dict(data)

    assert dto.sensor_station_id == "ClimateStation"
    assert dto.room_id == 101
    assert dto.raspberry_id == 1
    assert dto.name == "Station A"
    assert dto.status == "ACTIVE"
    assert dto.to_dict() == data


def test_threshold_config_dto_from_dict_and_to_dict() -> None:
    data = {
        "roomId": 101,
        "temperatureMax": 28.5,
        "temperatureMin": 18.0,
        "humidityMax": 60.0,
        "humidityMin": 30.0,
        "airQualityMax": 1200,
        "airQualityMin": 300,
    }

    dto = ThresholdConfigDTO.from_dict(data)

    assert dto.room_id == 101
    assert dto.temperature_max == 28.5
    assert dto.temperature_min == 18.0
    assert dto.humidity_max == 60.0
    assert dto.humidity_min == 30.0
    assert dto.air_quality_max == 1200
    assert dto.air_quality_min == 300
    assert dto.to_dict() == data


def test_room_occupancy_dto_from_dict_and_to_dict() -> None:
    data = {
        "roomId": 101,
        "minOccupancyRequired": 2,
        "currentOccupancy": 3,
        "privacyActive": True,
    }

    dto = RoomOccupancyDTO.from_dict(data)

    assert dto.room_id == 101
    assert dto.min_occupancy_required == 2
    assert dto.current_occupancy == 3
    assert dto.privacy_active is True
    assert dto.to_dict() == data


def test_raspberry_config_dto_from_dict_and_to_dict_with_nested_objects() -> None:
    data = {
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
    }

    dto = RaspberryConfigDTO.from_dict(data)

    assert dto.room_id == 101
    assert dto.thresholds is not None
    assert dto.thresholds.room_id == 101
    assert dto.occupancy is not None
    assert dto.occupancy.room_id == 101
    assert len(dto.sensor_stations) == 1
    assert dto.sensor_stations[0].sensor_station_id == "ClimateStation"
    assert dto.measurement_interval == 30
    assert dto.upload_interval == 60
    assert dto.privacy_mode is True
    assert dto.to_dict() == data


def test_raspberry_config_dto_from_dict_handles_missing_nested_values() -> None:
    data = {
        "roomId": 101,
        "sensorStations": [],
    }

    dto = RaspberryConfigDTO.from_dict(data)

    assert dto.room_id == 101
    assert dto.thresholds is None
    assert dto.occupancy is None
    assert dto.sensor_stations == []
    assert dto.measurement_interval is None
    assert dto.upload_interval is None
    assert dto.privacy_mode is None


def test_heartbeat_dto_to_dict() -> None:
    timestamp = datetime(2026, 5, 24, 20, 0, 0)
    dto = HeartbeatDTO(raspberry_id=1, timestamp=timestamp, status="ONLINE")

    assert dto.to_dict() == {
        "raspberryId": 1,
        "timestamp": timestamp.isoformat(),
        "status": "ONLINE",
    }


def test_raspberry_registration_dto_to_dict() -> None:
    dto = RaspberryRegistrationDTO(device_id="pi-001", room_id=101)

    assert dto.to_dict() == {
        "deviceId": "pi-001",
        "roomId": 101,
    }


def test_registration_response_dto_from_dict() -> None:
    data = {
        "raspberryId": 1,
        "config": {"roomId": 101},
    }

    dto = RegistrationResponseDTO.from_dict(data)

    assert dto.raspberry_id == 1
    assert dto.config == {"roomId": 101}


def test_sensor_measurement_dto_to_dict() -> None:
    timestamp = datetime(2026, 5, 24, 20, 0, 0)
    dto = SensorMeasurementDTO(
        sensor_station_id="ClimateStation",
        room_id=101,
        temperature=26.9,
        humidity=45.5,
        air_quality=125183,
        timestamp=timestamp,
    )

    assert dto.to_dict() == {
        "sensorStationId": "ClimateStation",
        "roomId": 101,
        "temperature": 26.9,
        "humidity": 45.5,
        "airQuality": 125183,
        "timestamp": timestamp.isoformat(),
    }


def test_sensor_data_batch_dto_to_dict() -> None:
    timestamp = datetime(2026, 5, 24, 20, 0, 0)
    measurement = SensorMeasurementDTO(
        sensor_station_id="ClimateStation",
        room_id=101,
        temperature=26.9,
        humidity=45.5,
        air_quality=125183,
        timestamp=timestamp,
    )
    dto = SensorDataBatchDTO(raspberry_id=1, measurements=[measurement])

    assert dto.to_dict() == {
        "raspberryId": 1,
        "measurements": [measurement.to_dict()],
    }


def test_sensor_station_assignment_dto_from_dict_and_to_dict() -> None:
    data = {
        "sensor_station_id": "ClimateStation",
        "room_id": "101",
        "raspberry_id": 1,
        "name": "Station A",
        "status": "ACTIVE",
    }

    dto = AssignmentDTO.from_dict(data)

    assert dto.sensor_station_id == "ClimateStation"
    assert dto.room_id == "101"
    assert dto.raspberry_id == 1
    assert dto.name == "Station A"
    assert dto.status == "ACTIVE"
    assert dto.to_dict() == data