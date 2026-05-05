from __future__ import annotations

from app.adapters.http.dto.threshold_dto import ThresholdConfigDTO
from app.domain.models import ThresholdConfig

class ThresholdMapper:
    @staticmethod
    def threshold_config_dto_to_domain(dto: ThresholdConfigDTO) -> ThresholdConfig:
        return ThresholdConfig(
            room_id=str(dto.room_id),
            temperature_max=dto.temperature_max,
            temperature_min=dto.temperature_min,
            humidity_max=dto.humidity_max,
            humidity_min=dto.humidity_min,
            air_quality_max=float(dto.air_quality_max) if dto.air_quality_max is not None else None,
            air_quality_min=float(dto.air_quality_min) if dto.air_quality_min is not None else None,
        )

    @staticmethod
    def threshold_config_domain_to_dto(domain: ThresholdConfig) -> ThresholdConfigDTO:
        return ThresholdConfigDTO(
            room_id=int(domain.room_id),
            temperature_max=domain.temperature_max,
            temperature_min=domain.temperature_min,
            humidity_max=domain.humidity_max,
            humidity_min=domain.humidity_min,
            air_quality_max=int(domain.air_quality_max) if domain.air_quality_max is not None else None,
            air_quality_min=int(domain.air_quality_min) if domain.air_quality_min is not None else None,
        )