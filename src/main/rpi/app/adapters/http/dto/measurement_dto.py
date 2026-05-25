from __future__ import annotations

from dataclasses import dataclass, field
from datetime import datetime
from typing import Any


@dataclass(slots=True)
class HeartbeatDTO:
    raspberry_id: int
    timestamp: datetime
    status: str
    connected_sensors: int | None = None

    def to_dict(self) -> dict[str, Any]:
        return {
            "raspberryId": self.raspberry_id,
            "timestamp": self.timestamp.isoformat(),
            "status": self.status,
            "connectedSensors": self.connected_sensors,
        }


@dataclass(slots=True)
class SensorMeasurementDTO:
    sensor_station_id: str
    room_id: int
    temperature: float
    humidity: float
    air_quality: int
    timestamp: datetime
    local_id: int | None = None

    def to_dict(self) -> dict[str, Any]:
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
    raspberry_id: int
    measurements: list[SensorMeasurementDTO] = field(default_factory=list)

    def to_dict(self) -> dict[str, Any]:
        return {
            "raspberryId": self.raspberry_id,
            "measurements": [measurement.to_dict() for measurement in self.measurements],
        }