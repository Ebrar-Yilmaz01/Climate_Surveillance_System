from __future__ import annotations

from app.adapters.http.dto.config_dto import RaspberryConfigDTO, SensorStationAssignmentDTO
from app.adapters.http.mappers.occupancy_mapper import (
    room_occupancy_domain_to_dto,
    room_occupancy_dto_to_domain,
)
from app.adapters.http.mappers.threshold_mapper import (
    threshold_config_domain_to_dto,
    threshold_config_dto_to_domain,
)
from app.domain.models import RaspberryConfig, SensorStationAssignment

class ConfigMapper:
    @staticmethod
    def sensor_station_assignment_dto_to_domain(dto: SensorStationAssignmentDTO,) -> SensorStationAssignment:
        return SensorStationAssignment(
        sensor_station_id=dto.sensor_station_id,
        room_id=str(dto.room_id) if dto.room_id is not None else None,
        raspberry_id=dto.raspberry_id,
        name=dto.name,
        status=dto.status,
    )

    @staticmethod
    def sensor_station_assignment_domain_to_dto(domain: SensorStationAssignment,) -> SensorStationAssignmentDTO:
        return SensorStationAssignmentDTO(
        sensor_station_id=domain.sensor_station_id,
        room_id=int(domain.room_id) if domain.room_id is not None else None,
        raspberry_id=domain.raspberry_id,
        name=domain.name,
        status=domain.status,
    )

    @staticmethod
    def raspberry_config_dto_to_domain(dto: RaspberryConfigDTO) -> RaspberryConfig:
        return RaspberryConfig(
        room_id=str(dto.room_id),
        thresholds=threshold_config_dto_to_domain(dto.thresholds) if dto.thresholds else None,
        occupancy=room_occupancy_dto_to_domain(dto.occupancy) if dto.occupancy else None,
        sensor_stations=[
            ConfigMapper.sensor_station_assignment_dto_to_domain(station)
            for station in dto.sensor_stations
        ],
        measurement_interval=dto.measurement_interval,
        upload_interval=dto.upload_interval,
        privacy_mode=dto.privacy_mode,
    )

    @staticmethod
    def raspberry_config_domain_to_dto(domain: RaspberryConfig) -> RaspberryConfigDTO:
        return RaspberryConfigDTO(
        room_id=int(domain.room_id),
        thresholds=threshold_config_domain_to_dto(domain.thresholds) if domain.thresholds else None,
        occupancy=room_occupancy_domain_to_dto(domain.occupancy) if domain.occupancy else None,
        sensor_stations=[
            ConfigMapper.sensor_station_assignment_domain_to_dto(station)
            for station in domain.sensor_stations
        ],
        measurement_interval=domain.measurement_interval,
        upload_interval=domain.upload_interval,
        privacy_mode=domain.privacy_mode,
    )