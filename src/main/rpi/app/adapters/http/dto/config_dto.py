"""
DTOs for Raspberry Pi configuration exchange.

This module defines DTOs for sensor station assignments and the complete
Raspberry Pi configuration payload exchanged with the backend.
"""

from __future__ import annotations

from dataclasses import dataclass, field
from typing import Any

from app.adapters.http.dto.occupancy_dto import RoomOccupancyDTO
from app.adapters.http.dto.threshold_dto import ThresholdConfigDTO


@dataclass(slots=True)
class SensorStationAssignmentDTO:
    """
    DTO representing a sensor station assignment in backend payloads.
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
            room_id=data.get("roomId"),
            raspberry_id=data.get("raspberryId"),
            name=data.get("name"),
            status=data.get("status"),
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


@dataclass(slots=True)
class RaspberryConfigDTO:
    """
    DTO representing the complete Raspberry Pi configuration payload.
    """

    room_id: int
    thresholds: ThresholdConfigDTO | None = None
    occupancy: RoomOccupancyDTO | None = None
    sensor_stations: list[SensorStationAssignmentDTO] = field(default_factory=list)
    measurement_interval: int | None = None
    upload_interval: int | None = None
    privacy_mode: bool | None = None

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> "RaspberryConfigDTO":
        """
        Creates a DTO from a backend response dictionary.

        :param data: backend payload data
        :return: parsed Raspberry configuration DTO
        """
        thresholds_data = data.get("thresholds")
        occupancy_data = data.get("occupancy")
        sensor_stations_data = data.get("sensorStations", [])

        return cls(
            room_id=int(data["roomId"]),
            thresholds=(
                ThresholdConfigDTO.from_dict(thresholds_data)
                if thresholds_data is not None
                else None
            ),
            occupancy=(
                RoomOccupancyDTO.from_dict(occupancy_data)
                if occupancy_data is not None
                else None
            ),
            sensor_stations=[
                SensorStationAssignmentDTO.from_dict(item)
                for item in sensor_stations_data
            ],
            measurement_interval=data.get("measurementInterval"),
            upload_interval=data.get("uploadInterval"),
            privacy_mode=data.get("privacyMode"),
        )

    def to_dict(self) -> dict[str, Any]:
        """
        Converts the DTO to the backend JSON payload format.

        :return: dictionary representation of the Raspberry configuration
        """
        return {
            "roomId": self.room_id,
            "thresholds": self.thresholds.to_dict() if self.thresholds is not None else None,
            "occupancy": self.occupancy.to_dict() if self.occupancy is not None else None,
            "sensorStations": [station.to_dict() for station in self.sensor_stations],
            "measurementInterval": self.measurement_interval,
            "uploadInterval": self.upload_interval,
            "privacyMode": self.privacy_mode,
        }