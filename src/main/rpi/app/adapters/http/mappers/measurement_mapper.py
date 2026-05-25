"""
Mapper for measurement upload data.

This module converts local measurement domain models into DTOs used for
backend upload.
"""

from __future__ import annotations

from app.adapters.http.dto.measurement_dto import SensorDataBatchDTO, SensorMeasurementDTO
from app.domain.models import Measurement


class MeasurementMapper:
    """
    Maps measurement domain models to upload DTOs.
    """

    @staticmethod
    def to_dto(local_id: int, domain: Measurement) -> SensorMeasurementDTO:
        """
        Converts a measurement domain model to a single upload DTO.

        :param local_id: local database identifier of the measurement
        :param domain: measurement domain model
        :return: sensor measurement DTO
        :raises ValueError: if the measurement has no room assignment
        """
        if domain.room_id is None:
            raise ValueError("Measurement.room_id must not be None for upload.")

        return SensorMeasurementDTO(
            local_id=int(local_id),
            sensor_station_id=domain.sensor_id,
            room_id=int(domain.room_id),
            temperature=domain.temperature,
            humidity=domain.humidity,
            air_quality=int(domain.air_quality),
            timestamp=domain.received_at.replace(tzinfo=None),
        )

    @staticmethod
    def to_batch_dto(
        raspberry_id: int,
        measurements: list[tuple[int, Measurement]],
    ) -> SensorDataBatchDTO:
        """
        Converts multiple local measurements to a batch upload DTO.

        :param raspberry_id: Raspberry Pi identifier
        :param measurements: list of local ids and measurement models
        :return: batch DTO for upload
        """
        return SensorDataBatchDTO(
            raspberry_id=raspberry_id,
            measurements=[
                MeasurementMapper.to_dto(local_id, measurement)
                for local_id, measurement in measurements
            ],
        )