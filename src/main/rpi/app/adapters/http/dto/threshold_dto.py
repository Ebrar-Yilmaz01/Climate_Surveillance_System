"""
DTOs for threshold configuration data.

This module defines the payload structure used to exchange room-specific
threshold values with the backend.
"""

from __future__ import annotations

from dataclasses import dataclass
from typing import Any


@dataclass(slots=True)
class ThresholdConfigDTO:
    """
    DTO representing room threshold configuration.
    """

    room_id: int
    temperature_max: float | None = None
    temperature_min: float | None = None
    humidity_max: float | None = None
    humidity_min: float | None = None
    air_quality_max: int | None = None
    air_quality_min: int | None = None

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> "ThresholdConfigDTO":
        """
        Creates a DTO from a backend response dictionary.

        :param data: backend payload data
        :return: parsed threshold configuration DTO
        """
        return cls(
            room_id=int(data["roomId"]),
            temperature_max=data.get("temperatureMax"),
            temperature_min=data.get("temperatureMin"),
            humidity_max=data.get("humidityMax"),
            humidity_min=data.get("humidityMin"),
            air_quality_max=data.get("airQualityMax"),
            air_quality_min=data.get("airQualityMin"),
        )

    def to_dict(self) -> dict[str, Any]:
        """
        Converts the DTO to the backend JSON payload format.

        :return: dictionary representation of the threshold configuration
        """
        return {
            "roomId": self.room_id,
            "temperatureMax": self.temperature_max,
            "temperatureMin": self.temperature_min,
            "humidityMax": self.humidity_max,
            "humidityMin": self.humidity_min,
            "airQualityMax": self.air_quality_max,
            "airQualityMin": self.air_quality_min,
        }