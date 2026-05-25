"""
DTO for incoming hint messages.

This module defines the payload structure used for hint notifications
received by the Raspberry Pi notification API.
"""

from __future__ import annotations

from dataclasses import dataclass


@dataclass(slots=True)
class HintDTO:
    """
    DTO representing a hint message payload.
    """

    sensorId: str | None
    roomId: str | None
    code: str
    text: str
    severity: str | None = None
    expiresAt: str | None = None