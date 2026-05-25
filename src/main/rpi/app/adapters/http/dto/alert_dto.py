"""
DTOs for reporting alerts to the backend.

This module defines the payload structure used to transfer alert
information from the Raspberry Pi runtime to the backend API.
"""

from __future__ import annotations

from dataclasses import dataclass
from datetime import datetime
from typing import Any


@dataclass(slots=True)
class AlertReportDTO:
    """
    DTO for transferring an alert report to the backend.
    """

    room_id: int
    message: str
    measurement_type: str
    threshold: float
    actual_value: float
    severity: str
    start_time: datetime
    end_time: datetime | None = None
    tip_id: int | None = None
    tip_text: str | None = None

    def to_dict(self) -> dict[str, Any]:
        """
        Converts the DTO to the backend JSON payload format.

        :return: dictionary representation of the alert report
        """
        return {
            "roomId": self.room_id,
            "message": self.message,
            "measurementType": self.measurement_type,
            "threshold": self.threshold,
            "actualValue": self.actual_value,
            "severity": self.severity,
            "startTime": self.start_time.isoformat(),
            "endTime": self.end_time.isoformat() if self.end_time else None,
            "tipId": self.tip_id,
            "tipText": self.tip_text,
        }