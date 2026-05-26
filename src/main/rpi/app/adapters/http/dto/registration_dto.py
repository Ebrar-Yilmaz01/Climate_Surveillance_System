"""
DTOs for Raspberry Pi registration.

This module defines request and response payload structures for device
registration with the backend.
"""

from __future__ import annotations

from dataclasses import dataclass
from typing import Any

from .config_dto import RaspberryConfigDTO


@dataclass(slots=True)
class RaspberryRegistrationDTO:
    """
    DTO representing a Raspberry Pi registration request.
    """

    device_id: str
    room_id: int | None = None

    def to_dict(self) -> dict[str, Any]:
        """
        Converts the DTO to the backend JSON payload format.

        :return: dictionary representation of the registration request
        """
        return {
            "deviceId": self.device_id,
            "roomId": self.room_id,
        }


@dataclass(slots=True)
class RegistrationResponseDTO:
    """
    DTO representing the backend response to a registration request.
    """

    raspberry_id: int
    config: RaspberryConfigDTO | None = None

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> "RegistrationResponseDTO":
        """
        Creates a DTO from a backend response dictionary.

        :param data: backend payload data
        :return: parsed registration response DTO
        """
        return cls(
            raspberry_id=int(data["raspberryId"]),
            config=data.get("config"),
        )