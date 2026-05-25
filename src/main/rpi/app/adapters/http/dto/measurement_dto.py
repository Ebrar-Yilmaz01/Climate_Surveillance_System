"""
DTOs for measurement and heartbeat payloads.

This module defines payload structures for Raspberry Pi heartbeat data,
individual sensor measurements, and batched measurement uploads.
"""

from __future__ import annotations

from dataclasses import dataclass, field
from datetime import datetime
from typing import Any


@dataclass(slots=True)
class HeartbeatDTO:
    """
    DTO representing an extended heartbeat payload.
    """

    raspberry_id: int
    timestamp: datetime
    status: str
    connected_sensors: int | None = None

    def to_dict(self) -> dict[str, Any]:
        """
        Converts the DTO to the backend JSON payload format.

        :return: dictionary representation of the heartbeat
        """
        return {
            "raspberryId": self.raspberry_id,
            "timestamp": self.timestamp.isoformat(),
            "status": self.status,
            "connectedSensors": self.connected_sensors,
        }


@dataclass(slots=True)
class SensorMeasurementDTO:
    """
    DTO representing a single sensor measurement payload.
    """

    sensor_station_id: str
    room_id: int
    temperature: float
    humidity: float
    air_quality: int
    timestamp: datetime
    local_id: int | None = None

    def to_dict(self) -> dict[str, Any]:
        """
        Converts the DTO to the backend JSON payload format.

        :return: dictionary representation of the measurement
        """
        return {
            "localId": self.local_id,
            "sensorStationId": self.sensor_station_id,
            "roomId": self.room_id,
            "temperature": self.temperature,
            "humidity": self.humidity,
            "airQuality": self.air_quality,
            "timestamp": self.timestamp.isoformat(),
        }


@dataclass(slots=True)
class SensorDataBatchDTO:
    """
    DTO representing a batch of sensor measurements for upload.
    """

    raspberry_id: int
    measurements: list[SensorMeasurementDTO] = field(default_factory=list)

    def to_dict(self) -> dict[str, Any]:
        """
        Converts the DTO to the backend JSON payload format.

        :return: dictionary representation of the measurement batch
        """
        return {
            "raspberryId": self.raspberry_id,
            "measurements": [measurement.to_dict() for measurement in self.measurements],
        }