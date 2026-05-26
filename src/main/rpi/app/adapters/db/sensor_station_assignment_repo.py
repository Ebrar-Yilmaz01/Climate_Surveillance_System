"""
Repository for persisting sensor station assignments.

This module stores and retrieves the mapping between sensor stations,
rooms, and Raspberry Pi devices in SQLite.
"""

from __future__ import annotations

from datetime import timezone, datetime

from app.adapters.db.database import Database
from app.domain.models import SensorStationAssignment


class SensorStationAssignmentRepository:
    """
    Repository for sensor station assignment records.
    """

    def __init__(self, database: Database) -> None:
        """
        Creates a sensor station assignment repository backed by SQLite.

        :param database: configured database wrapper
        """
        self.database = database

    def save(self, assignment: SensorStationAssignment) -> None:
        """
        Inserts or updates a single sensor station assignment.

        :param assignment: assignment to persist
        """
        updated_at = datetime.now(timezone.utc).isoformat()

        with self.database.connect() as connection:
            connection.execute(
                """
                INSERT INTO sensor_station_assignments (
                    sensor_station_id,
                    room_id,
                    raspberry_id,
                    name,
                    status,
                    updated_at
                )
                VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT(sensor_station_id) DO UPDATE SET
                    room_id = excluded.room_id,
                    raspberry_id = excluded.raspberry_id,
                    name = excluded.name,
                    status = excluded.status,
                    updated_at = excluded.updated_at
                """,
                (
                    assignment.sensor_station_id,
                    assignment.room_id,
                    assignment.raspberry_id,
                    assignment.name,
                    assignment.status,
                    updated_at,
                ),
            )
            connection.commit()

    def save_all(self, assignments: list[SensorStationAssignment]) -> None:
        """
        Inserts or updates multiple sensor station assignments.

        :param assignments: list of assignments to persist
        """
        updated_at = datetime.now(timezone.utc).isoformat()

        with self.database.connect() as connection:
            connection.executemany(
                """
                INSERT INTO sensor_station_assignments (
                    sensor_station_id,
                    room_id,
                    raspberry_id,
                    name,
                    status,
                    updated_at
                )
                VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT(sensor_station_id) DO UPDATE SET
                    room_id = excluded.room_id,
                    raspberry_id = excluded.raspberry_id,
                    name = excluded.name,
                    status = excluded.status,
                    updated_at = excluded.updated_at
                """,
                [
                    (
                        assignment.sensor_station_id,
                        assignment.room_id,
                        assignment.raspberry_id,
                        assignment.name,
                        assignment.status,
                        updated_at,
                    )
                    for assignment in assignments
                ],
            )
            connection.commit()

    def get_by_sensor_station_id(self, sensor_station_id: str) -> SensorStationAssignment | None:
        """
        Loads an assignment by sensor station identifier.

        :param sensor_station_id: sensor station identifier
        :return: matching assignment, or none if no record exists
        """
        with self.database.connect() as connection:
            row = connection.execute(
                """
                SELECT
                    sensor_station_id,
                    room_id,
                    raspberry_id,
                    name,
                    status
                FROM sensor_station_assignments
                WHERE sensor_station_id = ?
                """,
                (sensor_station_id,),
            ).fetchone()

        if row is None:
            return None

        return self._row_to_model(row)

    def list_by_room_id(self, room_id: str) -> list[SensorStationAssignment]:
        """
        Lists all sensor station assignments for a room.

        :param room_id: room identifier
        :return: assignments sorted by sensor station id
        """
        with self.database.connect() as connection:
            rows = connection.execute(
                """
                SELECT
                    sensor_station_id,
                    room_id,
                    raspberry_id,
                    name,
                    status
                FROM sensor_station_assignments
                WHERE room_id = ?
                ORDER BY sensor_station_id
                """,
                (room_id,),
            ).fetchall()

        return [self._row_to_model(row) for row in rows]

    def list_by_raspberry_id(self, raspberry_id: int) -> list[SensorStationAssignment]:
        """
        Lists all sensor station assignments for a Raspberry Pi.

        :param raspberry_id: raspberry identifier
        :return: assignments sorted by sensor station id
        """
        with self.database.connect() as connection:
            rows = connection.execute(
                """
                SELECT
                    sensor_station_id,
                    room_id,
                    raspberry_id,
                    name,
                    status
                FROM sensor_station_assignments
                WHERE raspberry_id = ?
                ORDER BY sensor_station_id
                """,
                (raspberry_id,),
            ).fetchall()

        return [self._row_to_model(row) for row in rows]

    def replace_for_room(
        self,
        room_id: str,
        assignments: list[SensorStationAssignment],
    ) -> None:
        """
        Replaces all assignments for a room with a new list.

        Existing rows for the room are deleted before the new assignments
        are inserted.

        :param room_id: room identifier
        :param assignments: complete list of room assignments
        """
        updated_at = datetime.now(timezone.utc).isoformat()

        with self.database.connect() as connection:
            connection.execute(
                """
                DELETE FROM sensor_station_assignments
                WHERE room_id = ?
                """,
                (room_id,),
            )

            connection.executemany(
                """
                INSERT INTO sensor_station_assignments (
                    sensor_station_id,
                    room_id,
                    raspberry_id,
                    name,
                    status,
                    updated_at
                )
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                [
                    (
                        assignment.sensor_station_id,
                        assignment.room_id,
                        assignment.raspberry_id,
                        assignment.name,
                        assignment.status,
                        updated_at,
                    )
                    for assignment in assignments
                ],
            )
            connection.commit()

    def delete_by_sensor_station_id(self, sensor_station_id: str) -> None:
        """
        Deletes a sensor station assignment by identifier.

        :param sensor_station_id: sensor station identifier
        """
        with self.database.connect() as connection:
            connection.execute(
                """
                DELETE FROM sensor_station_assignments
                WHERE sensor_station_id = ?
                """,
                (sensor_station_id,),
            )
            connection.commit()

    @staticmethod
    def _row_to_model(row) -> SensorStationAssignment:
        """
        Converts a SQLite row into a SensorStationAssignment model.

        :param row: database row
        :return: assignment model
        """
        return SensorStationAssignment(
            sensor_station_id=row["sensor_station_id"],
            room_id=row["room_id"],
            raspberry_id=row["raspberry_id"],
            name=row["name"],
            status=row["status"],
        )