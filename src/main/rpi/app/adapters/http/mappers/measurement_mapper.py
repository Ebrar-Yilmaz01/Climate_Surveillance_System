from __future__ import annotations

from app.adapters.http.dto.sensor_data_dto import SensorDataBatchDTO, SensorMeasurementDTO
from app.domain.models import Measurement

class MeasurementMapper:
    @staticmethod
    def measurement_domain_to_dto(domain: Measurement) -> SensorMeasurementDTO:
        if domain.room_id is None:
             raise ValueError("Measurement.room_id must not be None for upload.")

        return SensorMeasurementDTO(
             sensor_station_id=domain.sensor_id,
             room_id=int(domain.room_id),
             temperature=domain.temperature,
             humidity=domain.humidity,
             air_quality=int(domain.air_quality),
             timestamp=domain.received_at,
         )

    @staticmethod
    def measurements_domain_to_batch_dto(raspberry_id: int,measurements: list[Measurement],) -> SensorDataBatchDTO:
        return SensorDataBatchDTO(
             raspberry_id=raspberry_id,
             measurements=[MeasurementMapper.measurement_domain_to_dto(m) for m in measurements],
         )


