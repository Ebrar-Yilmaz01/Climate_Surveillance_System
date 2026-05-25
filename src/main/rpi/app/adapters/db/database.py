"""
SQLite database access and schema initialization for the Raspberry Pi runtime.

This module provides a small database wrapper that creates the local
SQLite database, opens configured connections, and initializes the
required application tables and indexes.
"""

from __future__ import annotations

import sqlite3
from pathlib import Path


class Database:
    """
    Small SQLite database wrapper for local Raspberry Pi persistence.
    """

    def __init__(self, db_path: str | Path) -> None:
        """
        Creates a database wrapper for the given SQLite file path.

        The parent directory is created automatically if it does not
        already exist.

        :param db_path: path to the SQLite database file
        """
        self.db_path = Path(db_path)
        self.db_path.parent.mkdir(parents=True, exist_ok=True)

    def connect(self) -> sqlite3.Connection:
        """
        Opens a SQLite connection with row access by column name.

        Foreign key checks are enabled for every connection.

        :return: configured SQLite connection
        """
        connection = sqlite3.connect(self.db_path)
        connection.row_factory = sqlite3.Row
        connection.execute("PRAGMA foreign_keys = ON;")
        return connection

    def initialize(self) -> None:
        """
        Creates the local database schema if it does not already exist.

        This includes tables for measurements, thresholds, occupancies,
        Raspberry Pi configuration, sensor station assignments, and alert
        state tracking, as well as supporting indexes and a default
        development assignment entry.
        """
        with self.connect() as connection:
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

            connection.execute(
                """
                CREATE TABLE IF NOT EXISTS thresholds (
                    room_id TEXT PRIMARY KEY,
                    temperature_max REAL,
                    temperature_min REAL,
                    humidity_max REAL,
                    humidity_min REAL,
                    air_quality_max REAL,
                    air_quality_min REAL,
                    updated_at TEXT NOT NULL
                )
                """
            )

            connection.execute(
                """
                CREATE TABLE IF NOT EXISTS occupancies (
                    room_id TEXT PRIMARY KEY,
                    min_occupancy_required INTEGER,
                    current_occupancy INTEGER,
                    privacy_active INTEGER NOT NULL DEFAULT 0,
                    updated_at TEXT NOT NULL
                )
                """
            )

            connection.execute(
                """
                CREATE TABLE IF NOT EXISTS configs (
                    room_id TEXT PRIMARY KEY,
                    measurement_interval INTEGER,
                    upload_interval INTEGER,
                    privacy_mode INTEGER,
                    updated_at TEXT NOT NULL
                )
                """
            )

            connection.execute(
                """
                CREATE TABLE IF NOT EXISTS sensor_station_assignments (
                    sensor_station_id TEXT PRIMARY KEY,
                    room_id TEXT,
                    raspberry_id INTEGER,
                    name TEXT,
                    status TEXT,
                    updated_at TEXT NOT NULL
                )
                """
            )

            connection.execute(
                """
                CREATE INDEX IF NOT EXISTS idx_sensor_station_assignments_room_id
                ON sensor_station_assignments(room_id)
                """
            )

            connection.execute(
                """
                CREATE INDEX IF NOT EXISTS idx_sensor_station_assignments_raspberry_id
                ON sensor_station_assignments(raspberry_id)
                """
            )

            connection.execute(
                """
                CREATE TABLE IF NOT EXISTS alert_states (
                    room_id TEXT NOT NULL,
                    warning_type TEXT NOT NULL,
                    message TEXT NOT NULL,
                    threshold REAL NOT NULL,
                    actual_value REAL NOT NULL,
                    severity TEXT NOT NULL,
                    direction TEXT,
                    start_time TEXT NOT NULL,
                    end_time TEXT,
                    tip_id INTEGER,
                    tip_text TEXT,
                    updated_at TEXT NOT NULL,
                    active INTEGER NOT NULL DEFAULT 1,
                    PRIMARY KEY (room_id, warning_type)
                )
                """
            )

            connection.execute(
                """
                CREATE INDEX IF NOT EXISTS idx_alert_states_room_active
                ON alert_states(room_id, active)
                """
            )

            # Seed a default sensor station assignment for local development.
            connection.execute(
                """
                INSERT OR IGNORE INTO sensor_station_assignments (
                    sensor_station_id,
                    room_id,
                    raspberry_id,
                    name,
                    status,
                    updated_at
                )
                VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
                """,
                ("ClimateStation", "B-2.14", 1, "ClimateStation", "active"),
            )

            connection.commit()