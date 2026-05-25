"""
Mapper for Raspberry Pi configuration data.

This module converts Raspberry Pi configuration objects between domain
models and HTTP DTOs.
"""

from __future__ import annotations

from app.adapters.http.dto.config_dto import RaspberryConfigDTO
from app.adapters.http.mappers.occupancy_mapper import OccupancyMapper
from app.adapters.http.mappers.sensor_station_assignment_mapper import SensorStationAssignmentMapper
from app.adapters.http.mappers.threshold_mapper import ThresholdMapper
from app.domain.models import RaspberryConfig


class ConfigMapper:
    """
    Maps Raspberry Pi configuration data between domain and DTO layers.
    """

    @staticmethod
    def from_dto(dto: RaspberryConfigDTO) -> RaspberryConfig:
        """
        Converts a configuration DTO to a domain model.

        :param dto: Raspberry configuration DTO
        :return: Raspberry configuration domain model
        """
        return RaspberryConfig(
            room_id=str(dto.room_id),
            thresholds=ThresholdMapper.from_dto(dto.thresholds)
            if dto.thresholds
            else None,
            occupancy=OccupancyMapper.from_dto(dto.occupancy)
            if dto.occupancy
            else None,
            sensor_stations=[
                SensorStationAssignmentMapper.from_dto(station)
                for station in dto.sensor_stations
            ],
            measurement_interval=dto.measurement_interval,
            upload_interval=dto.upload_interval,
            privacy_mode=dto.privacy_mode,
        )

    @staticmethod
    def to_dto(domain: RaspberryConfig) -> RaspberryConfigDTO:
        """
        Converts a configuration domain model to a DTO.

        :param domain: Raspberry configuration domain model
        :return: Raspberry configuration DTO
        """
        return RaspberryConfigDTO(
            room_id=int(domain.room_id),
            thresholds=ThresholdMapper.to_dto(domain.thresholds)
            if domain.thresholds
            else None,
            occupancy=OccupancyMapper.to_dto(domain.occupancy)
            if domain.occupancy
            else None,
            sensor_stations=[
                SensorStationAssignmentMapper.to_dto(station)
                for station in domain.sensor_stations
            ],
            measurement_interval=domain.measurement_interval,
            upload_interval=domain.upload_interval,
            privacy_mode=domain.privacy_mode,
        )