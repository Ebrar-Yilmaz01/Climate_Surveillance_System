from __future__ import annotations

from datetime import datetime

from app.adapters.db.database import Database
from app.domain.models import Measurement


class MeasurementRepository:
    def __init__(self, database: Database) -> None:
        self.database = database

    def save_measurement(self, measurement: Measurement) -> int:
        with self.database.connect() as connection:
            cursor = connection.execute(
                """
                INSERT INTO measurements (
                    sensor_id,
                    room_id,
                    temperature,
                    humidity,
                    air_quality,
                    received_at,
                    sequence_number,
                    uploaded
                ) VALUES (?, ?, ?, ?, ?, ?, ?, 0)
                """,
                (
                    measurement.sensor_id,
                    measurement.room_id,
                    measurement.temperature,
                    measurement.humidity,
                    measurement.air_quality,
                    measurement.received_at.isoformat(),
                    measurement.sequence_number,
                ),
            )
            connection.commit()
            return int(cursor.lastrowid)

    def get_pending_measurements(self, limit: int = 100) -> list[tuple[int, Measurement]]:
        with self.database.connect() as connection:
            rows = connection.execute(
                """
                SELECT
                    id,
                    sensor_id,
                    room_id,
                    temperature,
                    humidity,
                    air_quality,
                    received_at,
                    sequence_number
                FROM measurements
                WHERE uploaded = 0
                ORDER BY received_at ASC
                LIMIT ?
                """,
                (limit,),
            ).fetchall()

        return [
            (
                int(row["id"]),
                Measurement(
                    sensor_id=row["sensor_id"],
                    room_id=row["room_id"],
                    temperature=row["temperature"],
                    humidity=row["humidity"],
                    air_quality=row["air_quality"],
                    received_at=self._parse_datetime(row["received_at"]),
                    sequence_number=row["sequence_number"],
                ),
            )
            for row in rows
        ]

    def count_pending_measurements(self) -> int:
        with self.database.connect() as connection:
            row = connection.execute(
                """
                SELECT COUNT(*) AS pending_count
                FROM measurements
                WHERE uploaded = 0
                """
            ).fetchone()
        return int(row["pending_count"])

    def mark_measurements_uploaded(self, measurement_ids: list[int]) -> None:
        if not measurement_ids:
            return

        placeholders = ", ".join("?" for _ in measurement_ids)
        with self.database.connect() as connection:
            connection.execute(
                f"UPDATE measurements SET uploaded = 1 WHERE id IN ({placeholders})",
                tuple(measurement_ids),
            )
            connection.commit()

    def get_recent_measurements(self, room_id: str, limit: int = 5) -> list[Measurement]:
        with self.database.connect() as connection:
            rows = connection.execute(
                """
                SELECT
                    sensor_id,
                    room_id,
                    temperature,
                    humidity,
                    air_quality,
                    received_at,
                    sequence_number
                FROM measurements
                WHERE room_id = ?
                ORDER BY received_at DESC
                LIMIT ?
                """,
                (room_id, limit),
            ).fetchall()

        measurements = [
            Measurement(
                sensor_id=row["sensor_id"],
                room_id=row["room_id"],
                temperature=row["temperature"],
                humidity=row["humidity"],
                air_quality=row["air_quality"],
                received_at=self._parse_datetime(row["received_at"]),
                sequence_number=row["sequence_number"],
            )
            for row in rows
        ]
        measurements.reverse()
        return measurements

    def delete_measurement(self, measurement_id: int) -> None:
        with self.database.connect() as connection:
            connection.execute(
                """
                DELETE FROM measurements
                WHERE id = ?
                """,
                (measurement_id,),
            )
            connection.commit()

    @staticmethod
    def _parse_datetime(value: str) -> datetime:
        return datetime.fromisoformat(value)