from __future__ import annotations

from dataclasses import dataclass


@dataclass(slots=True)
class HintDTO:
    sensorId: str | None
    roomId: str | None
    code: str
    text: str
    severity: str | None = None
    expiresAt: str | None = None