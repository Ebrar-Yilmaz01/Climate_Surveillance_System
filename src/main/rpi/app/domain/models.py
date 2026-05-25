"""
Domain models for the Raspberry Pi climate monitoring runtime.

This module defines the core data structures used for measurements,
thresholds, alerts, device configuration, occupancy, and transient
runtime state.
"""

from __future__ import annotations

from dataclasses import dataclass, field
from datetime import datetime
from enum import Enum
from collections import defaultdict, deque
from typing import Deque


@dataclass(slots=True)
class Measurement:
    """
    Represents a single climate measurement received from a sensor station.
    """

    sensor_id: str
    room_id: str | None
    temperature: float
    humidity: float
    air_quality: float
    received_at: datetime
    sequence_number: int | None = None


@dataclass(slots=True)
class ThresholdConfig:
    """
    Defines the configured threshold limits for a room.
    """

    room_id: str
    temperature_max: float | None = None
    temperature_min: float | None = None
    humidity_max: float | None = None
    humidity_min: float | None = None
    air_quality_min: float | None = None


class WarningType(str, Enum):
    """
    Enumerates the supported warning categories.
    """

    TEMPERATURE = "temperature"
    HUMIDITY = "humidity"
    AIR_QUALITY = "air_quality"
    GENERAL = "general"


@dataclass(slots=True)
class ActiveAlert:
    """
    Represents an active or recently closed threshold alert for a room.
    """

    room_id: str
    warning_type: WarningType
    message: str
    threshold: float
    actual_value: float
    severity: str
    direction: str
    start_time: datetime
    end_time: datetime | None = None
    tip_id: int | None = None
    tip_text: str | None = None


@dataclass(slots=True)
class BleDeviceInfo:
    """
    Describes a discovered or connected BLE device.
    """

    address: str
    name: str | None = None
    sensor_id: str | None = None
    rssi: int | None = None


@dataclass(slots=True)
class RaspberryRegistration:
    """
    Represents the registration payload for a Raspberry Pi device.
    """

    device_id: str
    room_id: str | None = None


@dataclass(slots=True)
class RoomOccupancy:
    """
    Represents the occupancy and privacy state of a room.
    """

    room_id: str
    min_occupancy_required: int | None = None
    current_occupancy: int | None = None
    privacy_active: bool = False


@dataclass(slots=True)
class SensorStationAssignment:
    """
    Represents the assignment of a sensor station to a room and Raspberry Pi.
    """

    sensor_station_id: str
    room_id: str | None = None
    raspberry_id: int | None = None
    name: str | None = None
    status: str | None = None


@dataclass(slots=True)
class RaspberryConfig:
    """
    Represents the complete configuration state for a Raspberry Pi device.
    """

    room_id: str
    thresholds: ThresholdConfig | None = None
    occupancy: RoomOccupancy | None = None
    sensor_stations: list[SensorStationAssignment] = field(default_factory=list)
    measurement_interval: int | None = None
    upload_interval: int | None = None
    privacy_mode: bool | None = None


@dataclass(slots=True)
class RegistrationResult:
    """
    Represents the result of a Raspberry Pi registration request.
    """

    raspberry_id: int
    config: RaspberryConfig | None = None


@dataclass(slots=True)
class TransientMeasurementBuffer:
    """
    Stores recent in-memory measurements per room.

    The buffer is used for transient threshold evaluation when privacy
    mode prevents persistent storage of measurements.
    """

    window_size: int = 5
    _buffers: dict[str, Deque[Measurement]] = field(init=False)

    def __post_init__(self) -> None:
        """
        Initializes the per-room fixed-size measurement buffers.
        """
        self._buffers = defaultdict(lambda: deque(maxlen=self.window_size))

    def add(self, measurement: Measurement) -> None:
        """
        Adds a measurement to the transient room buffer.

        Measurements without a room assignment are ignored.

        :param measurement: measurement to buffer
        """
        if measurement.room_id is None:
            return
        self._buffers[measurement.room_id].append(measurement)

    def get_recent(self, room_id: str) -> list[Measurement]:
        """
        Returns the recent buffered measurements for a room.

        :param room_id: room identifier
        :return: list of recent measurements
        """
        return list(self._buffers.get(room_id, []))

    def clear_room(self, room_id: str) -> None:
        """
        Clears the transient measurement buffer for a room.

        :param room_id: room identifier
        """
        self._buffers.pop(room_id, None)


@dataclass(slots=True)
class HintMessage:
    """
    Represents a hint message that can be forwarded to the Arduino side.
    """

    sensor_id: str | None
    room_id: str | None
    code: str
    text: str
    severity: str | None = None
    expires_at: datetime | None = None