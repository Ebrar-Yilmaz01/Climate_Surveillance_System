from __future__ import annotations

from dataclasses import dataclass, field
from datetime import datetime
from enum import Enum


@dataclass(slots=True)
class Measurement:
    sensor_id: str
    room_id: str | None
    temperature: float
    humidity: float
    air_quality: float
    received_at: datetime
    sequence_number: int | None = None


@dataclass(slots=True)
class ThresholdConfig:
    room_id: str
    temperature_max: float | None = None
    temperature_min: float | None = None
    humidity_max: float | None = None
    humidity_min: float | None = None
    air_quality_max: float | None = None
    air_quality_min: float | None = None


class WarningType(str, Enum):
    TEMPERATURE = "temperature"
    HUMIDITY = "humidity"
    AIR_QUALITY = "air_quality"
    GENERAL = "general"


@dataclass(slots=True)
class ActiveAlert:
    room_id: str
    warning_type: WarningType
    message: str
    threshold: float
    actual_value: float
    severity: str
    start_time: datetime
    end_time: datetime | None = None
    tip_id: int | None = None
    tip_text: str | None = None


@dataclass(slots=True)
class BleDeviceInfo:
    address: str
    name: str | None = None
    sensor_id: str | None = None
    rssi: int | None = None


@dataclass(slots=True)
class RaspberryRegistration:
    device_id: str
    room_id: str | None = None


@dataclass(slots=True)
class RoomOccupancy:
    room_id: str
    min_occupancy_required: int | None = None
    current_occupancy: int | None = None
    privacy_active: bool = False


@dataclass(slots=True)
class SensorStationAssignment:
    sensor_station_id: str
    room_id: str | None = None
    raspberry_id: int | None = None
    name: str | None = None
    status: str | None = None


@dataclass(slots=True)
class RaspberryConfig:
    room_id: str
    thresholds: ThresholdConfig | None = None
    occupancy: RoomOccupancy | None = None
    sensor_stations: list[SensorStationAssignment] = field(default_factory=list)
    measurement_interval: int | None = None
    upload_interval: int | None = None
    privacy_mode: bool | None = None


@dataclass(slots=True)
class RegistrationResult:
    raspberry_id: int
    config: RaspberryConfig | None = None