from __future__ import annotations

from dataclasses import dataclass
from typing import Any


@dataclass(slots=True)
class RoomOccupancyDTO:
    room_id: int
    min_occupancy_required: int | None = None
    current_occupancy: int | None = None
    privacy_active: bool = False

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> "RoomOccupancyDTO":
        return cls(
            room_id=int(data["roomId"]),
            min_occupancy_required=data.get("minOccupancyRequired"),
            current_occupancy=data.get("currentOccupancy"),
            privacy_active=bool(data.get("privacyActive", False)),
        )

    def to_dict(self) -> dict[str, Any]:
        return {
            "roomId": self.room_id,
            "minOccupancyRequired": self.min_occupancy_required,
            "currentOccupancy": self.current_occupancy,
            "privacyActive": self.privacy_active,
        }