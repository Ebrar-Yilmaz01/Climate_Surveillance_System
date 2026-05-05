from __future__ import annotations

from dataclasses import dataclass, field
from datetime import datetime
from enum import Enum
from collections import defaultdict, deque
from typing import Deque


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
    
@dataclass(slots=True)
class TransientMeasurementBuffer:
    def __init__(self, window_size: int = 5) -> None:
        self._window_size = window_size
        self._buffers: dict[str, Deque[Measurement]] = defaultdict(
            lambda: deque(maxlen=self._window_size)
        )

    def add(self, measurement: Measurement) -> None:
        if measurement.room_id is None:
            return
        self._buffers[measurement.room_id].append(measurement)

    def get_recent(self, room_id: str) -> list[Measurement]:
        return list(self._buffers.get(room_id, []))

    def clear_room(self, room_id: str) -> None:
        self._buffers.pop(room_id, None)

@dataclass(slots=True)
class HintMessage:
    sensor_id: str | None
    room_id: str | None
    code: str
    text: str
    severity: str | None = None
    expires_at: datetime | None = None