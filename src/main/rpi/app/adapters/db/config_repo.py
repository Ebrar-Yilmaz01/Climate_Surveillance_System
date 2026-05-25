"""
Repository for persisting Raspberry Pi configuration data.

This module stores, loads, and deletes room-related configuration
records such as measurement intervals, upload intervals, and privacy mode.
"""

from __future__ import annotations

from datetime import datetime, timezone

from app.adapters.db.database import Database
from app.domain.models import RaspberryConfig


class ConfigRepository:
    """
    Repository for Raspberry Pi configuration records.
    """

    def __init__(self, database: Database) -> None:
        """
        Creates a configuration repository backed by SQLite.

        :param database: configured database wrapper
        """
        self.database = database

    def save(self, config: RaspberryConfig) -> None:
        """
        Inserts or updates a configuration record for a room.

        :param config: configuration to persist
        """
        updated_at = datetime.now(timezone.utc).isoformat()

        with self.database.connect() as connection:
            connection.execute(
                """
                INSERT INTO configs (
                    room_id,
                    measurement_interval,
                    upload_interval,
                    privacy_mode,
                    updated_at
                )
                VALUES (?, ?, ?, ?, ?)
                ON CONFLICT(room_id) DO UPDATE SET
                    measurement_interval = excluded.measurement_interval,
                    upload_interval = excluded.upload_interval,
                    privacy_mode = excluded.privacy_mode,
                    updated_at = excluded.updated_at
                """,
                (
                    config.room_id,
                    config.measurement_interval,
                    config.upload_interval,
                    self._bool_to_int(config.privacy_mode),
                    updated_at,
                ),
            )
            connection.commit()

    def get(self) -> RaspberryConfig | None:
        """
        Returns the most recently updated configuration record.

        :return: latest configuration, or none if no record exists
        """
        with self.database.connect() as connection:
            row = connection.execute(
                """
                SELECT
                    room_id,
                    measurement_interval,
                    upload_interval,
                    privacy_mode
                FROM configs
                ORDER BY updated_at DESC
                LIMIT 1
                """
            ).fetchone()

        if row is None:
            return None

        return RaspberryConfig(
            room_id=row["room_id"],
            measurement_interval=row["measurement_interval"],
            upload_interval=row["upload_interval"],
            privacy_mode=self._int_to_bool(row["privacy_mode"]),
        )

    def get_by_room_id(self, room_id: str) -> RaspberryConfig | None:
        """
        Returns the configuration for a specific room.

        :param room_id: room identifier
        :return: matching configuration, or none if no record exists
        """
        with self.database.connect() as connection:
            row = connection.execute(
                """
                SELECT
                    room_id,
                    measurement_interval,
                    upload_interval,
                    privacy_mode
                FROM configs
                WHERE room_id = ?
                """,
                (room_id,),
            ).fetchone()

        if row is None:
            return None

        return RaspberryConfig(
            room_id=row["room_id"],
            measurement_interval=row["measurement_interval"],
            upload_interval=row["upload_interval"],
            privacy_mode=self._int_to_bool(row["privacy_mode"]),
        )

    def delete_by_room_id(self, room_id: str) -> None:
        """
        Deletes the configuration record for a room.

        :param room_id: room identifier
        """
        with self.database.connect() as connection:
            connection.execute(
                "DELETE FROM configs WHERE room_id = ?",
                (room_id,),
            )
            connection.commit()

    @staticmethod
    def _bool_to_int(value: bool | None) -> int | None:
        """
        Converts a boolean configuration flag to an integer for SQLite.

        :param value: boolean value or none
        :return: 1, 0, or none
        """
        if value is None:
            return None
        return 1 if value else 0

    @staticmethod
    def _int_to_bool(value: int | None) -> bool | None:
        """
        Converts an integer configuration flag to a boolean.

        :param value: integer value or none
        :return: boolean value or none
        """
        if value is None:
            return None
        return bool(value)