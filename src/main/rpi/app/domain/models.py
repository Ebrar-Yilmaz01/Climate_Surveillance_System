from __future__ import annotations

from dataclasses import dataclass
from datetime import datetime, timezone
from enum import Enum


@dataclass
class Measurement:
    sensor_id: str
    room_id: str | None
    temperature: float
    humidity: float
    air_quality: float 
    received_at: datetime


@dataclass
class ThresholdConfig:
    room_id: str
    temperature_max: float | None
    humidity_max: float | None
    humidity_min: float | None
    air_quality_max: float | None


class WarningType(str, Enum):
    TEMPERATURE = "temperature"
    HUMIDITY = "humidity"
    AIR_QUALITY = "air_quality"
    GENERAL = "general"


@dataclass(slots=True)
class WarningState:
    active: bool
    warning_type: WarningType
    message: str | None = None


@dataclass(slots=True)
class BleDeviceInfo:
    address: str
    name: str | None = None
    sensor_id: str | None = None
    rssi: int | None = None