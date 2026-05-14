from __future__ import annotations

from enum import Enum

from app.domain.models import ActiveAlert


class ArduinoCommand(str, Enum):
    TEST = "TEST"
    WEB_DISC = "WEB_DISC"
    RESET = "RESET"


class CommandBuilder:
    def __init__(self) -> None:
        self._active_commands_by_type: dict[str, str] = {}

    def commands_for_active_alerts(self, alerts: list[ActiveAlert]) -> list[str]:
        current_commands_by_type = self.active_commands_for_alerts(alerts)
        previous_commands_by_type = self._active_commands_by_type

        commands_to_send: list[str] = []

        warning_keys = sorted(
            set(previous_commands_by_type.keys()) | set(current_commands_by_type.keys())
        )

        for warning_key in warning_keys:
            previous_command = previous_commands_by_type.get(warning_key)
            current_command = current_commands_by_type.get(warning_key)

            if previous_command == current_command:
                continue

            if previous_command is not None and current_command is None:
                commands_to_send.append(previous_command)
                continue

            if previous_command is None and current_command is not None:
                commands_to_send.append(current_command)
                continue

            if previous_command is not None and current_command is not None:
                commands_to_send.append(previous_command)
                commands_to_send.append(current_command)

        self._active_commands_by_type = current_commands_by_type
        return commands_to_send

    def active_commands_for_alerts(self, alerts: list[ActiveAlert]) -> dict[str, str]:
        commands: dict[str, str] = {}

        for alert in alerts:
            if getattr(alert, "end_time", None) is not None:
                continue

            warning_key = self._warning_key(alert)
            command = self._build_alert_command(alert)

            if warning_key is not None and command is not None:
                commands[warning_key] = command

        return commands

    def command_for_webapp_disconnected(self) -> str:
        return ArduinoCommand.WEB_DISC.value

    def command_for_frontend_message(self, text: str) -> str | None:
        sanitized = " ".join(text.strip().split())
        if not sanitized:
            return None
        return f"MSG: {sanitized}"

    def command_for_test(self) -> str:
        return ArduinoCommand.TEST.value

    def command_for_reset_all(self) -> str:
        self._active_commands_by_type.clear()
        return ArduinoCommand.RESET.value

    def _build_alert_command(self, alert: ActiveAlert) -> str | None:
        warning_type = self._normalize_warning_type(getattr(alert, "warning_type", None))
        direction = self._normalize_direction(getattr(alert, "direction", None))
        severity = self._normalize_severity(getattr(alert, "severity", None))

        if severity is None:
            return None

        if warning_type in {"TEMPERATURE", "TEMP"}:
            if direction == "high":
                return f"TEMP_HIGH{severity}"
            if direction == "low":
                return f"TEMP_LOW{severity}"
            return None

        if warning_type in {"HUMIDITY", "HUM"}:
            if direction == "high":
                return f"HUM_HIGH{severity}"
            if direction == "low":
                return f"HUM_LOW{severity}"
            return None

        if warning_type in {"AIR_QUALITY", "AIRQUALITY", "AIR"}:
            return f"AIR_OFF{severity}"

        return None

    def _warning_key(self, alert: ActiveAlert) -> str | None:
        warning_type = self._normalize_warning_type(getattr(alert, "warning_type", None))

        if warning_type in {"TEMPERATURE", "TEMP"}:
            return "TEMPERATURE"
        if warning_type in {"HUMIDITY", "HUM"}:
            return "HUMIDITY"
        if warning_type in {"AIR_QUALITY", "AIRQUALITY", "AIR"}:
            return "AIR_QUALITY"

        return None

    @staticmethod
    def _normalize_warning_type(warning_type: object) -> str:
        if warning_type is None:
            return ""

        if hasattr(warning_type, "name"):
            return str(warning_type.name).upper()

        if hasattr(warning_type, "value"):
            return str(warning_type.value).upper()

        return str(warning_type).upper()

    @staticmethod
    def _normalize_direction(direction: object) -> str:
        if direction is None:
            return ""
        return str(direction).strip().lower()

    @staticmethod
    def _normalize_severity(severity: object) -> str | None:
        if severity is None:
            return None

        normalized = str(severity).strip().lower()

        if normalized == "low":
            return "1"
        if normalized == "medium":
            return "2"
        if normalized == "high":
            return "3"

        return None