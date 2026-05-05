from __future__ import annotations

from app.adapters.http.dto.occupancy_dto import RoomOccupancyDTO
from app.domain.models import RoomOccupancy

class OccupancyMapper:
    @staticmethod
    def room_occupancy_dto_to_domain(dto: RoomOccupancyDTO) -> RoomOccupancy:
        return RoomOccupancy(
            room_id=str(dto.room_id),
            min_occupancy_required=dto.min_occupancy_required,
            current_occupancy=dto.current_occupancy,
            privacy_active=dto.privacy_active,
        )

    @staticmethod
    def room_occupancy_domain_to_dto(domain: RoomOccupancy) -> RoomOccupancyDTO:
        return RoomOccupancyDTO(
            room_id=int(domain.room_id),
            min_occupancy_required=domain.min_occupancy_required,
            current_occupancy=domain.current_occupancy,
            privacy_active=domain.privacy_active,
        )