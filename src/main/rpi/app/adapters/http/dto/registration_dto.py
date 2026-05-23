from __future__ import annotations

from dataclasses import dataclass
from typing import Any
from .config_dto import RaspberryConfigDTO

@dataclass(slots=True)
class RaspberryRegistrationDTO:
    device_id: str
    room_id: int | None = None

    def to_dict(self) -> dict[str, Any]:
        return {
            "deviceId": self.device_id,
            "roomId": self.room_id,
        }


@dataclass(slots=True)
class RegistrationResponseDTO:
    raspberry_id: int
    config: RaspberryConfigDTO | None = None

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> "RegistrationResponseDTO":
        return cls(
            raspberry_id=int(data["raspberryId"]),
            config=data.get("config"),
        )