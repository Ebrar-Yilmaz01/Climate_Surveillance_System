# tests/unit/adapters/http/mappers/test_mapper.py
from __future__ import annotations

from datetime import datetime
from types import SimpleNamespace

import pytest

from app.adapters.http.dto.config_dto import (
    RaspberryConfigDTO,
    SensorStationAssignmentDTO as ConfigSensorStationAssignmentDTO,
)
from app.adapters.http.dto.hint_dto import HintDTO
from app.adapters.http.dto.occupancy_dto import RoomOccupancyDTO
from app.adapters.http.dto.registration_dto import RegistrationResponseDTO
from app.adapters.http.dto.sensor_station_assignment_dto import (
    SensorStationAssignmentDTO as AssignmentDTO,
)
from app.adapters.http.dto.threshold_dto import ThresholdConfigDTO
from app.adapters.http.mappers.alert_mapper import AlertMapper
from app.adapters.http.mappers.config_mapper import ConfigMapper
from app.adapters.http.mappers.hint_mapper import HintMapper
from app.adapters.http.mappers.measurement_mapper import MeasurementMapper
from app.adapters.http.mappers.occupancy_mapper import OccupancyMapper
from app.adapters.http.mappers.registration_mapper import RegistrationMapper
from app.adapters.http.mappers.sensor_station_assignment_mapper import (
    SensorStationAssignmentMapper,
)
from app.adapters.http.mappers.threshold_mapper import ThresholdMapper
from app.domain.models import (
    HintMessage,
    Measurement,
    RaspberryConfig,
    RaspberryRegistration,
    RoomOccupancy,
    SensorStationAssignment,
    ThresholdConfig,
)


def test_threshold_mapper_from_dto() -> None:
    dto = ThresholdConfigDTO(
        room_id=101,
        temperature_max=28.5,
        temperature_min=18.0,
        humidity_max=60.0,
        humidity_min=30.0,
        air_quality_max=1200,
        air_quality_min=300,
    )

    domain = ThresholdMapper.from_dto(dto)

    assert domain.room_id == "101"
    assert domain.temperature_max == 28.5
    assert domain.temperature_min == 18.0
    assert domain.humidity_max == 60.0
    assert domain.humidity_min == 30.0
    assert domain.air_quality_min == 300.0
    assert not hasattr(domain, "air_quality_max")

def test_threshold_mapper_to_dto() -> None:
    domain = ThresholdConfig(
        room_id="101",
        temperature_max=28.5,
        temperature_min=18.0,
        humidity_max=60.0,
        humidity_min=30.0,
        air_quality_min=300.0,
    )

    dto = ThresholdMapper.to_dto(domain)

    assert dto.room_id == 101
    assert dto.temperature_max == 28.5
    assert dto.temperature_min == 18.0
    assert dto.humidity_max == 60.0
    assert dto.humidity_min == 30.0
    assert dto.air_quality_max is None
    assert dto.air_quality_min == 300


def test_occupancy_mapper_from_dto() -> None:
    dto = RoomOccupancyDTO(
        room_id=101,
        min_occupancy_required=2,
        current_occupancy=3,
        privacy_active=True,
    )

    domain = OccupancyMapper.from_dto(dto)

    assert domain.room_id == "101"
    assert domain.min_occupancy_required == 2
    assert domain.current_occupancy == 3
    assert domain.privacy_active is True


def test_occupancy_mapper_to_dto() -> None:
    domain = RoomOccupancy(
        room_id="101",
        min_occupancy_required=2,
        current_occupancy=3,
        privacy_active=True,
    )

    dto = OccupancyMapper.to_dto(domain)

    assert dto.room_id == 101
    assert dto.min_occupancy_required == 2
    assert dto.current_occupancy == 3
    assert dto.privacy_active is True


def test_sensor_station_assignment_mapper_roundtrip() -> None:
    dto = AssignmentDTO(
        sensor_station_id="ClimateStation",
        room_id="101",
        raspberry_id=1,
        name="Station A",
        status="ACTIVE",
    )

    domain = SensorStationAssignmentMapper.from_dto(dto)
    mapped_back = SensorStationAssignmentMapper.to_dto(domain)

    assert domain.sensor_station_id == "ClimateStation"
    assert domain.room_id == "101"
    assert mapped_back == dto


def test_config_mapper_from_dto_maps_nested_objects() -> None:
    dto = RaspberryConfigDTO(
        room_id=101,
        thresholds=ThresholdConfigDTO(
            room_id=101,
            temperature_max=28.5,
            temperature_min=18.0,
            humidity_max=60.0,
            humidity_min=30.0,
            air_quality_max=1200,
            air_quality_min=300,
        ),
        occupancy=RoomOccupancyDTO(
            room_id=101,
            min_occupancy_required=2,
            current_occupancy=3,
            privacy_active=True,
        ),
        sensor_stations=[
            ConfigSensorStationAssignmentDTO(
                sensor_station_id="ClimateStation",
                room_id=101,
                raspberry_id=1,
                name="Station A",
                status="ACTIVE",
            )
        ],
        measurement_interval=30,
        upload_interval=60,
        privacy_mode=True,
    )

    domain = ConfigMapper.from_dto(dto)

    assert domain.room_id == "101"
    assert domain.thresholds is not None
    assert domain.thresholds.room_id == "101"
    assert domain.occupancy is not None
    assert domain.occupancy.room_id == "101"
    assert len(domain.sensor_stations) == 1
    assert domain.sensor_stations[0].sensor_station_id == "ClimateStation"
    assert domain.measurement_interval == 30
    assert domain.upload_interval == 60
    assert domain.privacy_mode is True


def test_config_mapper_to_dto_maps_nested_objects() -> None:
    domain = RaspberryConfig(
        room_id="101",
        thresholds=ThresholdConfig(
            room_id="101",
            temperature_max=28.5,
            temperature_min=18.0,
            humidity_max=60.0,
            humidity_min=30.0,
            air_quality_min=300.0,
        ),
        occupancy=RoomOccupancy(
            room_id="101",
            min_occupancy_required=2,
            current_occupancy=3,
            privacy_active=True,
        ),
        sensor_stations=[
            SensorStationAssignment(
                sensor_station_id="ClimateStation",
                room_id="101",
                raspberry_id=1,
                name="Station A",
                status="ACTIVE",
            )
        ],
        measurement_interval=30,
        upload_interval=60,
        privacy_mode=True,
    )

    dto = ConfigMapper.to_dto(domain)

    assert dto.room_id == 101
    assert dto.thresholds is not None
    assert dto.thresholds.room_id == 101
    assert dto.thresholds.air_quality_max is None
    assert dto.thresholds.air_quality_min == 300
    assert dto.occupancy is not None
    assert dto.occupancy.room_id == 101
    assert len(dto.sensor_stations) == 1
    assert dto.sensor_stations[0].sensor_station_id == "ClimateStation"


def test_hint_mapper_from_dto_parses_expires_at() -> None:
    dto = HintDTO(
        sensorId="ClimateStation",
        roomId="101",
        code="AIR_QUALITY_HIGH",
        text="Open the window",
        severity="HIGH",
        expiresAt="2026-05-24T20:00:00",
    )

    domain = HintMapper.from_dto(dto)

    assert domain.sensor_id == "ClimateStation"
    assert domain.room_id == "101"
    assert domain.code == "AIR_QUALITY_HIGH"
    assert domain.expires_at == datetime.fromisoformat("2026-05-24T20:00:00")


def test_hint_mapper_to_dto_serializes_expires_at() -> None:
    domain = HintMessage(
        sensor_id="ClimateStation",
        room_id="101",
        code="AIR_QUALITY_HIGH",
        text="Open the window",
        severity="HIGH",
        expires_at=datetime(2026, 5, 24, 20, 0, 0),
    )

    dto = HintMapper.to_dto(domain)

    assert dto.sensorId == "ClimateStation"
    assert dto.roomId == "101"
    assert dto.expiresAt == "2026-05-24T20:00:00"


def test_registration_mapper_to_dto() -> None:
    domain = RaspberryRegistration(device_id="pi-001", room_id="101")

    dto = RegistrationMapper.to_dto(domain)

    assert dto.device_id == "pi-001"
    assert dto.room_id == 101


def test_registration_mapper_from_dto() -> None:
    dto = RegistrationResponseDTO(raspberry_id=1, config={"roomId": 101})

    domain = RegistrationMapper.from_dto(dto)

    assert domain.raspberry_id == 1
    assert domain.config == {"roomId": 101}


def test_measurement_mapper_to_dto() -> None:
    domain = Measurement(
        sensor_id="ClimateStation",
        room_id="101",
        temperature=26.9,
        humidity=45.5,
        air_quality=125183.0,
        received_at=datetime(2026, 5, 24, 20, 0, 0),
    )

    dto = MeasurementMapper.to_dto(domain)

    assert dto.sensor_station_id == "ClimateStation"
    assert dto.room_id == 101
    assert dto.air_quality == 125183
    assert dto.timestamp == datetime(2026, 5, 24, 20, 0, 0)


def test_measurement_mapper_to_dto_raises_when_room_id_is_none() -> None:
    domain = Measurement(
        sensor_id="ClimateStation",
        room_id=None,
        temperature=26.9,
        humidity=45.5,
        air_quality=125183.0,
        received_at=datetime(2026, 5, 24, 20, 0, 0),
    )

    with pytest.raises(ValueError, match="room_id must not be None"):
        MeasurementMapper.to_dto(domain)


def test_alert_mapper_to_dto() -> None:
    domain = SimpleNamespace(
        room_id="101",
        message="Too hot",
        warning_type=SimpleNamespace(value="TEMPERATURE"),
        threshold=25.0,
        actual_value=27.3,
        severity="HIGH",
        start_time=datetime(2026, 5, 24, 20, 0, 0),
        end_time=None,
        tip_id=1,
        tip_text="Open a window",
    )

    dto = AlertMapper.to_dto(domain)

    assert dto.room_id == 101
    assert dto.measurement_type == "TEMPERATURE"
    assert dto.threshold == 25.0
    assert dto.actual_value == 27.3