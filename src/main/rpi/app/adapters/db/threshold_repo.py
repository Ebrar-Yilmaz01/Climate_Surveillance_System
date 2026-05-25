"""
Repository for persisting threshold configuration data.

This module stores and retrieves room-specific threshold values in
SQLite and supports replacing the complete threshold set.
"""

from __future__ import annotations

from datetime import datetime, timezone

from app.adapters.db.database import Database
from app.domain.models import ThresholdConfig


class ThresholdRepository:
    """
    Repository for room threshold configuration records.
    """

    def __init__(self, database: Database) -> None:
        """
        Creates a threshold repository backed by SQLite.

        :param database: configured database wrapper
        """
        self.database = database

    def save(self, threshold: ThresholdConfig) -> None:
        """
        Inserts or updates a single threshold configuration.

        :param threshold: threshold configuration to persist
        """
        with self.database.connect() as connection:
            connection.execute(
                """
                INSERT INTO thresholds (
                    room_id,
                    temperature_max,
                    temperature_min,
                    humidity_max,
                    humidity_min,
                    air_quality_min,
                    updated_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(room_id) DO UPDATE SET
                    temperature_max = excluded.temperature_max,
                    temperature_min = excluded.temperature_min,
                    humidity_max = excluded.humidity_max,
                    humidity_min = excluded.humidity_min,
                    air_quality_min = excluded.air_quality_min,
                    updated_at = excluded.updated_at
                """,
                (
                    threshold.room_id,
                    threshold.temperature_max,
                    threshold.temperature_min,
                    threshold.humidity_max,
                    threshold.humidity_min,
                    threshold.air_quality_min,
                    datetime.now(timezone.utc).isoformat(),
                ),
            )
            connection.commit()

    def replace_all(self, thresholds: list[ThresholdConfig]) -> None:
        """
        Replaces all stored thresholds with a new list.

        Existing threshold rows are deleted before the new values are inserted.

        :param thresholds: complete list of threshold configurations
        """
        timestamp = datetime.now(timezone.utc).isoformat()

        with self.database.connect() as connection:
            connection.execute("DELETE FROM thresholds")

            for threshold in thresholds:
                connection.execute(
                    """
                    INSERT INTO thresholds (
                        room_id,
                        temperature_max,
                        temperature_min,
                        humidity_max,
                        humidity_min,
                        air_quality_min,
                        updated_at
                    ) VALUES (?, ?, ?, ?, ?, ?, ?)
                    """,
                    (
                        threshold.room_id,
                        threshold.temperature_max,
                        threshold.temperature_min,
                        threshold.humidity_max,
                        threshold.humidity_min,
                        threshold.air_quality_min,
                        timestamp,
                    ),
                )

            connection.commit()

    def get_threshold(self, room_id: str | int) -> ThresholdConfig | None:
        """
        Loads the threshold configuration for a room.

        :param room_id: room identifier
        :return: matching threshold configuration, or none if no record exists
        """
        with self.database.connect() as connection:
            row = connection.execute(
                """
                SELECT
                    room_id,
                    temperature_max,
                    temperature_min,
                    humidity_max,
                    humidity_min,
                    air_quality_min
                FROM thresholds
                WHERE room_id = ?
                """,
                (str(room_id),),
            ).fetchone()

        if row is None:
            return None

        return ThresholdConfig(
            room_id=row["room_id"],
            temperature_max=row["temperature_max"],
            temperature_min=row["temperature_min"],
            humidity_max=row["humidity_max"],
            humidity_min=row["humidity_min"],
            air_quality_min=row["air_quality_min"],
        )

    def get_all_thresholds(self) -> list[ThresholdConfig]:
        """
        Returns all stored threshold configurations.

        :return: list of threshold configurations sorted by room id
        """
        with self.database.connect() as connection:
            rows = connection.execute(
                """
                SELECT
                    room_id,
                    temperature_max,
                    temperature_min,
                    humidity_max,
                    humidity_min,
                    air_quality_min
                FROM thresholds
                ORDER BY room_id
                """
            ).fetchall()

        return [
            ThresholdConfig(
                room_id=row["room_id"],
                temperature_max=row["temperature_max"],
                temperature_min=row["temperature_min"],
                humidity_max=row["humidity_max"],
                humidity_min=row["humidity_min"],
                air_quality_min=row["air_quality_min"],
            )
            for row in rows
        ]