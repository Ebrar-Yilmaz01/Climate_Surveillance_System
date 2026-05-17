from __future__ import annotations

from app.adapters.http.dto.registration_dto import (
    RaspberryRegistrationDTO,
    RegistrationResponseDTO,
)
from app.domain.models import RaspberryRegistration, RegistrationResult

class RegistrationMapper:
    @staticmethod
    def to_dto(domain: RaspberryRegistration) -> RaspberryRegistrationDTO:
        return RaspberryRegistrationDTO(
            device_id=domain.device_id,
            room_id=int(domain.room_id) if domain.room_id is not None else None,
        )

    @staticmethod
    def from_dto(
        dto: RegistrationResponseDTO,
    ) -> RegistrationResult:
        return RegistrationResult(
            raspberry_id=dto.raspberry_id,
            config=dto.config,
        )