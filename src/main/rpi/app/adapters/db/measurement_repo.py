"""
Repository for persisting and retrieving measurement records.

This module stores incoming sensor measurements in SQLite and provides
query helpers for pending uploads, recent measurements, and cleanup.
"""

from __future__ import annotations

from datetime import datetime

from app.adapters.db.database import Database
from app.domain.models import Measurement


class MeasurementRepository:
    """
    Repository for local measurement persistence.
    """

    def __init__(self, database: Database) -> None:
        """
        Creates a measurement repository backed by SQLite.

        :param database: configured database wrapper
        """
        self.database = database

    def save_measurement(self, measurement: Measurement) -> int:
        """
        Stores a measurement as pending upload.

        The measurement is inserted with uploaded=0 so it can later be
        picked up by the synchronization logic.

        :param measurement: measurement to persist
        :return: database row id of the inserted record
        """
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
        """
        Returns measurements that still need to be uploaded.

        Results are ordered by receive time so older measurements are sent first.

        :param limit: maximum number of rows to return
        :return: list of database ids paired with measurement objects
        """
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
        """
        Returns the number of measurements that still need upload.

        :return: count of pending measurements
        """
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
        """
        Marks a list of measurements as uploaded.

        :param measurement_ids: database ids of uploaded measurements
        """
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
        """
        Returns the most recent measurements for a room.

        Results are read in descending order and then reversed so the
        returned list is in chronological order.

        :param room_id: room identifier
        :param limit: maximum number of rows to return
        :return: list of recent measurements in ascending time order
        """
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
        """
        Deletes a measurement by database id.

        :param measurement_id: database row id
        """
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
        """
        Parses a stored ISO datetime string.

        :param value: datetime string from the database
        :return: parsed datetime object
        """
        return datetime.fromisoformat(value)