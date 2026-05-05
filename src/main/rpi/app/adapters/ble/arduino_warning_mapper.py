from __future__ import annotations

from enum import Enum

from app.domain.models import ActiveAlert


class ArduinoCommand(str, Enum):
    TEST = "TEST"
    TEMP_OFF = "TEMP_OFF"
    HUM_OFF = "HUM_OFF"
    AIR_OFF = "AIR_OFF"
    WEB_DISC = "WEB_DISC"
    RESET = "RESET"


class ArduinoWarningMapper:
    def __init__(self) -> None:
        self._active_warning_commands: set[str] = set()

    def commands_for_active_alerts(self, alerts: list[ActiveAlert]) -> list[str]:
        current_commands = self.active_commands_for_alerts(alerts)

        commands_to_send: list[str] = []

        newly_active = current_commands - self._active_warning_commands
        resolved = self._active_warning_commands - current_commands

        for command in sorted(newly_active):
            commands_to_send.append(command)

        for command in sorted(resolved):
            commands_to_send.append(command)

        self._active_warning_commands = current_commands
        return commands_to_send

    def active_commands_for_alerts(self, alerts: list[ActiveAlert]) -> set[str]:
        commands: set[str] = set()

        for alert in alerts:
            if getattr(alert, "end_time", None) is not None:
                continue

            command = self._map_alert_to_command(alert)
            if command is not None:
                commands.add(command)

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
        self._active_warning_commands.clear()
        return ArduinoCommand.RESET.value

    def _map_alert_to_command(self, alert: ActiveAlert) -> str | None:
        warning_type = getattr(alert, "warning_type", None)
        normalized = self._normalize_warning_type(warning_type)

        if normalized in {"TEMPERATURE", "TEMP"}:
            return ArduinoCommand.TEMP_OFF.value
        if normalized in {"HUMIDITY", "HUM"}:
            return ArduinoCommand.HUM_OFF.value
        if normalized in {"AIR_QUALITY", "AIRQUALITY", "AIR"}:
            return ArduinoCommand.AIR_OFF.value

        return None

    def _normalize_warning_type(self, warning_type: object) -> str:
        if warning_type is None:
            return ""

        if hasattr(warning_type, "name"):
            return str(warning_type.name).upper()

        if hasattr(warning_type, "value"):
            return str(warning_type.value).upper()

        return str(warning_type).upper()