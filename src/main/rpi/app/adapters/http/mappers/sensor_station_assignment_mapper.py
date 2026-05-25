"""
Mapper for sensor station assignment data.

This module converts sensor station assignment objects between domain
models and HTTP DTOs.
"""

from __future__ import annotations

from app.adapters.http.dto.sensor_station_assignment_dto import (
    SensorStationAssignmentDTO,
)
from app.domain.models import SensorStationAssignment


class SensorStationAssignmentMapper:
    """
    Maps sensor station assignment data between domain and DTO layers.
    """

    @staticmethod
    def from_dto(dto: SensorStationAssignmentDTO) -> SensorStationAssignment:
        """
        Converts an assignment DTO to a domain model.

        :param dto: sensor station assignment DTO
        :return: assignment domain model
        """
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
        """
        Converts an assignment domain model to a DTO.

        :param assignment: assignment domain model
        :return: sensor station assignment DTO
        """
        return SensorStationAssignmentDTO(
            sensor_station_id=assignment.sensor_station_id,
            room_id=assignment.room_id,
            raspberry_id=assignment.raspberry_id,
            name=assignment.name,
            status=assignment.status,
        )