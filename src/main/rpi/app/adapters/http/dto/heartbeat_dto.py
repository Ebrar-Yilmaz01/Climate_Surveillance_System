from __future__ import annotations

from dataclasses import dataclass
from datetime import datetime
from typing import Any


@dataclass(slots=True)
class HeartbeatDTO:
    raspberry_id: int
    timestamp: datetime
    status: str = "ONLINE"

    def to_dict(self) -> dict[str, Any]:
        return {
            "raspberryId": self.raspberry_id,
            "timestamp": self.timestamp.isoformat(),
            "status": self.status,
        }