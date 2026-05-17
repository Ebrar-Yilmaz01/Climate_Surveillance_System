from __future__ import annotations

from dataclasses import dataclass


@dataclass(slots=True)
class SensorStationAssignmentDTO:
    sensor_station_id: str
    room_id: str
    raspberry_id: int
    name: str
    status: str

    @classmethod
    def from_dict(cls, data: dict) -> "SensorStationAssignmentDTO":
        return cls(
            sensor_station_id=str(data["sensor_station_id"]),
            room_id=str(data["room_id"]),
            raspberry_id=int(data["raspberry_id"]),
            name=str(data["name"]),
            status=str(data["status"]),
        )

    def to_dict(self) -> dict:
        return {
            "sensor_station_id": self.sensor_station_id,
            "room_id": self.room_id,
            "raspberry_id": self.raspberry_id,
            "name": self.name,
            "status": self.status,
        }