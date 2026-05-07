from __future__ import annotations

from dataclasses import dataclass
from typing import Any


@dataclass(slots=True)
class ThresholdConfigDTO:
    room_id: int
    temperature_max: float | None = None
    temperature_min: float | None = None
    humidity_max: float | None = None
    humidity_min: float | None = None
    air_quality_max: int | None = None
    air_quality_min: int | None = None

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> "ThresholdConfigDTO":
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
        return {
            "roomId": self.room_id,
            "temperatureMax": self.temperature_max,
            "temperatureMin": self.temperature_min,
            "humidityMax": self.humidity_max,
            "humidityMin": self.humidity_min,
            "airQualityMax": self.air_quality_max,
            "airQualityMin": self.air_quality_min,
        }