from __future__ import annotations

import sqlite3
from pathlib import Path

from app.domain.models import Measurement


class SQLiteRepository:
    def __init__(self, db_path: str | Path) -> None:
        self.db_path = Path(db_path)
        self.db_path.parent.mkdir(parents=True, exist_ok=True)

    def initialize(self) -> None:
        with sqlite3.connect(self.db_path) as connection:
            connection.execute("PRAGMA foreign_keys = ON;")
            connection.execute(
                """
                CREATE TABLE IF NOT EXISTS measurements (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    sensor_id TEXT NOT NULL,
                    room_id TEXT,
                    temperature REAL NOT NULL,
                    humidity REAL NOT NULL,
                    air_quality REAL NOT NULL,
                    received_at TEXT NOT NULL,
                    sequence_number INTEGER,
                    uploaded INTEGER NOT NULL DEFAULT 0
                )
                """
            )
            connection.execute(
                """
                CREATE INDEX IF NOT EXISTS idx_measurements_uploaded_received_at
                ON measurements(uploaded, received_at)
                """
            )
            connection.commit()

    def save_measurement(self, measurement: Measurement) -> int:
        with sqlite3.connect(self.db_path) as connection:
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
        with sqlite3.connect(self.db_path) as connection:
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
                row[0],
                Measurement(
                    sensor_id=row[1],
                    room_id=row[2],
                    temperature=row[3],
                    humidity=row[4],
                    air_quality=row[5],
                    received_at=self._parse_datetime(row[6]),
                    sequence_number=row[7],
                ),
            )
            for row in rows
        ]

    def mark_measurements_uploaded(self, measurement_ids: list[int]) -> None:
        if not measurement_ids:
            return

        placeholders = ", ".join("?" for _ in measurement_ids)
        with sqlite3.connect(self.db_path) as connection:
            connection.execute(
                f"UPDATE measurements SET uploaded = 1 WHERE id IN ({placeholders})",
                tuple(measurement_ids),
            )
            connection.commit()

    @staticmethod
    def _parse_datetime(value: str):
        from datetime import datetime

        return datetime.fromisoformat(value)