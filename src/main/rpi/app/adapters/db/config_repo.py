from __future__ import annotations

from datetime import datetime, timezone

from app.adapters.db.database import Database
from app.domain.models import RaspberryConfig


class ConfigRepository:
    def __init__(self, database: Database) -> None:
        self.database = database

    def save(self, config: RaspberryConfig) -> None:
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
        with self.database.connect() as connection:
            connection.execute(
                "DELETE FROM configs WHERE room_id = ?",
                (room_id,),
            )
            connection.commit()

    @staticmethod
    def _bool_to_int(value: bool | None) -> int | None:
        if value is None:
            return None
        return 1 if value else 0

    @staticmethod
    def _int_to_bool(value: int | None) -> bool | None:
        if value is None:
            return None
        return bool(value)