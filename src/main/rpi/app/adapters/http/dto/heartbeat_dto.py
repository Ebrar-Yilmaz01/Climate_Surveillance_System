"""
DTO for heartbeat communication.

This module defines the payload structure used to send heartbeat
information to the backend.
"""

from __future__ import annotations

from dataclasses import dataclass
from datetime import datetime
from typing import Any


@dataclass(slots=True)
class HeartbeatDTO:
    """
    DTO representing a Raspberry Pi heartbeat payload.
    """

    raspberry_id: int
    timestamp: datetime
    status: str = "ONLINE"

    def to_dict(self) -> dict[str, Any]:
        """
        Converts the DTO to the backend JSON payload format.

        :return: dictionary representation of the heartbeat
        """
        return {
            "raspberryId": self.raspberry_id,
            "timestamp": self.timestamp.isoformat(),
            "status": self.status,
        }