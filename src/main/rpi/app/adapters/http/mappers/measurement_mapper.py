from __future__ import annotations

from app.adapters.http.dto.measurement_dto import SensorDataBatchDTO, SensorMeasurementDTO
from app.domain.models import Measurement


class MeasurementMapper:
    @staticmethod
    def to_dto(local_id: int, domain: Measurement) -> SensorMeasurementDTO:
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
        return SensorDataBatchDTO(
            raspberry_id=raspberry_id,
            measurements=[
                MeasurementMapper.to_dto(local_id, measurement)
                for local_id, measurement in measurements
            ],
        )