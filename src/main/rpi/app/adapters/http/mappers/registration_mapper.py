"""
Mapper for Raspberry Pi registration data.

This module converts registration-related data between domain models and
HTTP DTOs.
"""

from __future__ import annotations

from app.adapters.http.dto.registration_dto import (
    RaspberryRegistrationDTO,
    RegistrationResponseDTO,
)
from app.domain.models import RaspberryRegistration, RegistrationResult


class RegistrationMapper:
    """
    Maps Raspberry registration data between domain and DTO layers.
    """

    @staticmethod
    def to_dto(domain: RaspberryRegistration) -> RaspberryRegistrationDTO:
        """
        Converts a registration domain model to a DTO.

        :param domain: registration domain model
        :return: registration request DTO
        """
        return RaspberryRegistrationDTO(
            device_id=domain.device_id,
            room_id=int(domain.room_id) if domain.room_id is not None else None,
        )

    @staticmethod
    def from_dto(
        dto: RegistrationResponseDTO,
    ) -> RegistrationResult:
        """
        Converts a registration response DTO to a domain model.

        :param dto: registration response DTO
        :return: registration result domain model
        """
        return RegistrationResult(
            raspberry_id=dto.raspberry_id,
            config=dto.config,
        )