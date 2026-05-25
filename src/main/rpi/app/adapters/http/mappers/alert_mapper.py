"""
Mapper for alert report data.

This module converts alert domain models into DTOs used for backend
communication.
"""

from __future__ import annotations

from app.adapters.http.dto.alert_dto import AlertReportDTO
from app.domain.models import ActiveAlert


class AlertMapper:
    """
    Maps alert domain models to backend DTOs.
    """

    @staticmethod
    def to_dto(domain: ActiveAlert) -> AlertReportDTO:
        """
        Converts an active alert domain model to an alert report DTO.

        :param domain: alert domain model
        :return: alert report DTO
        """
        return AlertReportDTO(
            room_id=int(domain.room_id),
            message=domain.message,
            measurement_type=domain.warning_type.value,
            threshold=domain.threshold,
            actual_value=domain.actual_value,
            severity=domain.severity,
            start_time=domain.start_time.replace(tzinfo=None),
            end_time=domain.end_time.replace(tzinfo=None) if domain.end_time else None,
            tip_id=domain.tip_id,
            tip_text=domain.tip_text,
        )