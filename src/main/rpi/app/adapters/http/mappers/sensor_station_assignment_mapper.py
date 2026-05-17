from __future__ import annotations

from app.adapters.http.dto.sensor_station_assignment_dto import (
    SensorStationAssignmentDTO,
)
from app.domain.models import SensorStationAssignment


class SensorStationAssignmentMapper:
    @staticmethod
    def from_dto(dto: SensorStationAssignmentDTO) -> SensorStationAssignment:
        return SensorStationAssignment(
            sensor_station_id=dto.sensor_station_id,
            room_id=dto.room_id,
            raspberry_id=dto.raspberry_id,
            name=dto.name,
            status=dto.status,
        )

    @staticmethod
    def to_dto(
        assignment: SensorStationAssignment,
    ) -> SensorStationAssignmentDTO:
        return SensorStationAssignmentDTO(
            sensor_station_id=assignment.sensor_station_id,
            room_id=assignment.room_id,
            raspberry_id=assignment.raspberry_id,
            name=assignment.name,
            status=assignment.status,
        )