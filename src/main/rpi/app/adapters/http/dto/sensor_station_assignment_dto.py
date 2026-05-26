"""
DTOs for sensor station assignment data.

This module defines the payload structure used to exchange sensor
station assignment information with the backend.
"""

from __future__ import annotations

from dataclasses import dataclass
from typing import Any


@dataclass(slots=True)
class SensorStationAssignmentDTO:
    """
    DTO representing a sensor station assignment.
    """

    sensor_station_id: str
    room_id: int | None = None
    raspberry_id: int | None = None
    name: str | None = None
    status: str | None = None

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> "SensorStationAssignmentDTO":
        """
        Creates a DTO from a backend response dictionary.

        :param data: backend payload data
        :return: parsed sensor station assignment DTO
        """
        return cls(
            sensor_station_id=str(data["sensorStationId"]),
            room_id=int(data["roomId"]) if data.get("roomId") is not None else None,
            raspberry_id=(
                int(data["raspberryId"]) if data.get("raspberryId") is not None else None
            ),
            name=str(data["name"]) if data.get("name") is not None else None,
            status=str(data["status"]) if data.get("status") is not None else None,
        )

    def to_dict(self) -> dict[str, Any]:
        """
        Converts the DTO to the backend JSON payload format.

        :return: dictionary representation of the assignment
        """
        return {
            "sensorStationId": self.sensor_station_id,
            "roomId": self.room_id,
            "raspberryId": self.raspberry_id,
            "name": self.name,
            "status": self.status,
        }