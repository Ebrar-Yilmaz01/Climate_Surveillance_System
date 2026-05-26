"""
Mapper for threshold configuration data.

This module converts threshold configuration objects between domain
models and HTTP DTOs.
"""

from __future__ import annotations

from app.adapters.http.dto.threshold_dto import ThresholdConfigDTO
from app.domain.models import ThresholdConfig


class ThresholdMapper:
    """
    Maps threshold configuration data between domain and DTO layers.
    """

    @staticmethod
    def from_dto(dto: ThresholdConfigDTO) -> ThresholdConfig:
        """
        Converts a threshold DTO to a domain model.

        :param dto: threshold configuration DTO
        :return: threshold configuration domain model
        """
        return ThresholdConfig(
            room_id=str(dto.room_id),
            temperature_max=dto.temperature_max,
            temperature_min=dto.temperature_min,
            humidity_max=dto.humidity_max,
            humidity_min=dto.humidity_min,
            air_quality_min=float(dto.air_quality_min)
            if dto.air_quality_min is not None
            else None,
        )

    @staticmethod
    def to_dto(domain: ThresholdConfig) -> ThresholdConfigDTO:
        """
        Converts a threshold domain model to a DTO.

        :param domain: threshold configuration domain model
        :return: threshold configuration DTO
        """
        return ThresholdConfigDTO(
            room_id=int(domain.room_id),
            temperature_max=domain.temperature_max,
            temperature_min=domain.temperature_min,
            humidity_max=domain.humidity_max,
            humidity_min=domain.humidity_min,
            air_quality_max=None,
            air_quality_min=int(domain.air_quality_min)
            if domain.air_quality_min is not None
            else None,
        )