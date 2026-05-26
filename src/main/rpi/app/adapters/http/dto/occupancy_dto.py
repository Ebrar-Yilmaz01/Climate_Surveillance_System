"""
DTOs for room occupancy data.

This module defines the payload structure used for room occupancy and
privacy state exchange with the backend.
"""

from __future__ import annotations

from dataclasses import dataclass
from typing import Any


@dataclass(slots=True)
class RoomOccupancyDTO:
    """
    DTO representing room occupancy and privacy state.
    """

    room_id: int
    min_occupancy_required: int | None = None
    current_occupancy: int | None = None
    privacy_active: bool = False

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> "RoomOccupancyDTO":
        """
        Creates a DTO from a backend response dictionary.

        :param data: backend payload data
        :return: parsed occupancy DTO
        """
        return cls(
            room_id=int(data["roomId"]),
            min_occupancy_required=data.get("minOccupancyRequired"),
            current_occupancy=data.get("currentOccupancy"),
            privacy_active=bool(data.get("privacyActive", False)),
        )

    def to_dict(self) -> dict[str, Any]:
        """
        Converts the DTO to the backend JSON payload format.

        :return: dictionary representation of the occupancy data
        """
        return {
            "roomId": self.room_id,
            "minOccupancyRequired": self.min_occupancy_required,
            "currentOccupancy": self.current_occupancy,
            "privacyActive": self.privacy_active,
        }