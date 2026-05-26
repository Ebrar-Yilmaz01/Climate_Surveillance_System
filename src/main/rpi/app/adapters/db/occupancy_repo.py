"""
Repository for persisting room occupancy information.

This module stores occupancy data in SQLite and provides helpers for
updating, replacing, and reading privacy-related room state.
"""

from __future__ import annotations

from datetime import datetime, timezone

from app.adapters.db.database import Database
from app.domain.models import RoomOccupancy


class OccupancyRepository:
    """
    Repository for room occupancy records.
    """

    def __init__(self, database: Database) -> None:
        """
        Creates an occupancy repository backed by SQLite.

        :param database: configured database wrapper
        """
        self.database = database

    def save(self, occupancy: RoomOccupancy) -> None:
        """
        Inserts or updates a single occupancy record.

        :param occupancy: occupancy state to persist
        """
        with self.database.connect() as connection:
            connection.execute(
                """
                INSERT INTO occupancies (
                    room_id,
                    min_occupancy_required,
                    current_occupancy,
                    privacy_active,
                    updated_at
                ) VALUES (?, ?, ?, ?, ?)
                ON CONFLICT(room_id) DO UPDATE SET
                    min_occupancy_required = excluded.min_occupancy_required,
                    current_occupancy = excluded.current_occupancy,
                    privacy_active = excluded.privacy_active,
                    updated_at = excluded.updated_at
                """,
                (
                    occupancy.room_id,
                    occupancy.min_occupancy_required,
                    occupancy.current_occupancy,
                    int(occupancy.privacy_active),
                    datetime.now(timezone.utc).isoformat(),
                ),
            )
            connection.commit()

    def replace_all(self, occupancies: list[RoomOccupancy]) -> None:
        """
        Replaces all occupancy records with the provided list.

        Existing entries are deleted before the new set is inserted.

        :param occupancies: complete list of occupancy states
        """
        timestamp = datetime.now(timezone.utc).isoformat()

        with self.database.connect() as connection:
            connection.execute("DELETE FROM occupancies")

            for occupancy in occupancies:
                connection.execute(
                    """
                    INSERT INTO occupancies (
                        room_id,
                        min_occupancy_required,
                        current_occupancy,
                        privacy_active,
                        updated_at
                    ) VALUES (?, ?, ?, ?, ?)
                    """,
                    (
                        occupancy.room_id,
                        occupancy.min_occupancy_required,
                        occupancy.current_occupancy,
                        int(occupancy.privacy_active),
                        timestamp,
                    ),
                )

            connection.commit()

    def get_occupancy(self, room_id: str | int) -> RoomOccupancy | None:
        """
        Loads the occupancy state for a room.

        :param room_id: room identifier
        :return: matching occupancy record, or none if no record exists
        """
        with self.database.connect() as connection:
            row = connection.execute(
                """
                SELECT
                    room_id,
                    min_occupancy_required,
                    current_occupancy,
                    privacy_active
                FROM occupancies
                WHERE room_id = ?
                """,
                (str(room_id),),
            ).fetchone()

        if row is None:
            return None

        return RoomOccupancy(
            room_id=row["room_id"],
            min_occupancy_required=row["min_occupancy_required"],
            current_occupancy=row["current_occupancy"],
            privacy_active=bool(row["privacy_active"]),
        )

    def is_privacy_active(self, room_id: str | int) -> bool:
        """
        Returns whether privacy mode is active for a room.

        :param room_id: room identifier
        :return: true if privacy mode is active, otherwise false
        """
        occupancy = self.get_occupancy(room_id)
        return occupancy.privacy_active if occupancy is not None else False