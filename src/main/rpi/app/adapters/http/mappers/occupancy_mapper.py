"""
Mapper for room occupancy data.

This module converts occupancy objects between domain models and HTTP DTOs.
"""

from __future__ import annotations

from app.adapters.http.dto.occupancy_dto import RoomOccupancyDTO
from app.domain.models import RoomOccupancy


class OccupancyMapper:
    """
    Maps room occupancy data between domain and DTO layers.
    """

    @staticmethod
    def from_dto(dto: RoomOccupancyDTO) -> RoomOccupancy:
        """
        Converts an occupancy DTO to a domain model.

        :param dto: occupancy DTO
        :return: occupancy domain model
        """
        return RoomOccupancy(
            room_id=str(dto.room_id),
            min_occupancy_required=dto.min_occupancy_required,
            current_occupancy=dto.current_occupancy,
            privacy_active=dto.privacy_active,
        )

    @staticmethod
    def to_dto(domain: RoomOccupancy) -> RoomOccupancyDTO:
        """
        Converts an occupancy domain model to a DTO.

        :param domain: occupancy domain model
        :return: occupancy DTO
        """
        return RoomOccupancyDTO(
            room_id=int(domain.room_id),
            min_occupancy_required=domain.min_occupancy_required,
            current_occupancy=domain.current_occupancy,
            privacy_active=domain.privacy_active,
        )