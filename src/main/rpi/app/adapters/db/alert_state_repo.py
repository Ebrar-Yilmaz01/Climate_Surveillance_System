from __future__ import annotations

from datetime import datetime, timezone

from app.adapters.db.database import Database
from app.domain.models import ActiveAlert, WarningType


class AlertStateRepository:
    def __init__(self, database: Database) -> None:
        self.database = database

    def save_alert(self, alert: ActiveAlert) -> None:
        with self.database.connect() as connection:
            connection.execute(
                """
                INSERT INTO alert_states (
                    room_id,
                    warning_type,
                    message,
                    threshold,
                    actual_value,
                    severity,
                    direction,
                    start_time,
                    end_time,
                    tip_id,
                    tip_text,
                    updated_at,
                    active
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1)
                ON CONFLICT(room_id, warning_type) DO UPDATE SET
                    message = excluded.message,
                    threshold = excluded.threshold,
                    actual_value = excluded.actual_value,
                    severity = excluded.severity,
                    direction = excluded.direction,
                    start_time = excluded.start_time,
                    end_time = excluded.end_time,
                    tip_id = excluded.tip_id,
                    tip_text = excluded.tip_text,
                    updated_at = excluded.updated_at,
                    active = excluded.active
                """,
                (
                    alert.room_id,
                    alert.warning_type.value,
                    alert.message,
                    alert.threshold,
                    alert.actual_value,
                    alert.severity,
                    alert.direction,
                    alert.start_time.isoformat(),
                    alert.end_time.isoformat() if alert.end_time else None,
                    alert.tip_id,
                    alert.tip_text,
                    datetime.now(timezone.utc).isoformat(),
                ),
            )
            connection.commit()

    def get_alert(
        self,
        room_id: str | int,
        warning_type: WarningType,
    ) -> ActiveAlert | None:
        with self.database.connect() as connection:
            row = connection.execute(
                """
                SELECT
                    room_id,
                    warning_type,
                    message,
                    threshold,
                    actual_value,
                    severity,
                    direction,
                    start_time,
                    end_time,
                    tip_id,
                    tip_text
                FROM alert_states
                WHERE room_id = ? AND warning_type = ? AND active = 1
                """,
                (str(room_id), warning_type.value),
            ).fetchone()

        if row is None:
            return None

        return ActiveAlert(
            room_id=row["room_id"],
            warning_type=WarningType(row["warning_type"]),
            message=row["message"],
            threshold=row["threshold"],
            actual_value=row["actual_value"],
            severity=row["severity"],
            direction=row["direction"],
            start_time=self._parse_datetime(row["start_time"]),
            end_time=self._parse_datetime(row["end_time"]) if row["end_time"] else None,
            tip_id=row["tip_id"],
            tip_text=row["tip_text"],
        )

    def get_active_alerts(self, room_id: str | int) -> list[ActiveAlert]:
        with self.database.connect() as connection:
            rows = connection.execute(
                """
                SELECT
                    room_id,
                    warning_type,
                    message,
                    threshold,
                    actual_value,
                    severity,
                    direction,
                    start_time,
                    end_time,
                    tip_id,
                    tip_text
                FROM alert_states
                WHERE room_id = ? AND active = 1
                ORDER BY warning_type
                """,
                (str(room_id),),
            ).fetchall()

        return [
            ActiveAlert(
                room_id=row["room_id"],
                warning_type=WarningType(row["warning_type"]),
                message=row["message"],
                threshold=row["threshold"],
                actual_value=row["actual_value"],
                severity=row["severity"],
                direction=row["direction"],
                start_time=self._parse_datetime(row["start_time"]),
                end_time=self._parse_datetime(row["end_time"]) if row["end_time"] else None,
                tip_id=row["tip_id"],
                tip_text=row["tip_text"],
            )
            for row in rows
        ]

    def clear_alert(self, room_id: str | int, warning_type: WarningType) -> None:
        now = datetime.now(timezone.utc).isoformat()

        with self.database.connect() as connection:
            connection.execute(
                """
                UPDATE alert_states
                SET active = 0,
                    end_time = ?,
                    updated_at = ?
                WHERE room_id = ? AND warning_type = ?
                """,
                (
                    now,
                    now,
                    str(room_id),
                    warning_type.value,
                ),
            )
            connection.commit()

    @staticmethod
    def _parse_datetime(value: str) -> datetime:
        return datetime.fromisoformat(value)