"""
Mapper for hint message data.

This module converts hint payloads between HTTP DTOs and domain models.
"""

from __future__ import annotations

from datetime import datetime

from app.domain.models import HintMessage
from app.adapters.http.dto.hint_dto import HintDTO


class HintMapper:
    """
    Maps hint message data between DTO and domain layers.
    """

    @staticmethod
    def from_dto(dto: HintDTO) -> HintMessage:
        """
        Converts a hint DTO to a domain model.

        :param dto: incoming hint DTO
        :return: hint domain model
        """
        return HintMessage(
            sensor_id=dto.sensorId,
            room_id=dto.roomId,
            code=dto.code,
            text=dto.text,
            severity=dto.severity,
            expires_at=datetime.fromisoformat(dto.expiresAt) if dto.expiresAt else None,
        )

    @staticmethod
    def to_dto(hint: HintMessage) -> HintDTO:
        """
        Converts a hint domain model to a DTO.

        :param hint: hint domain model
        :return: hint DTO
        """
        return HintDTO(
            sensorId=hint.sensor_id,
            roomId=hint.room_id,
            code=hint.code,
            text=hint.text,
            severity=hint.severity,
            expiresAt=hint.expires_at.isoformat() if hint.expires_at else None,
        )