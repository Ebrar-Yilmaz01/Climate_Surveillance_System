"""
Command builder for Arduino BLE messages.

This module maps active alert state and utility actions to compact
command strings understood by the Arduino side.
"""

from __future__ import annotations

from enum import Enum

from app.domain.models import ActiveAlert


class ArduinoCommand(str, Enum):
    """
    Enumerates the fixed non-alert commands supported by Arduino.
    """

    TEST = "TEST"
    WEB_DISC = "WEB_DISC"
    RESET = "RESET"


class CommandBuilder:
    """
    Builds Arduino command strings for alerts and control actions.

    The builder also tracks previously active alert commands so that only
    relevant command changes need to be sent to the device.
    """

    def __init__(self) -> None:
        """
        Creates a new command builder instance.
        """
        self._active_commands_by_type: dict[str, str] = {}

    def commands_for_active_alerts(self, alerts: list[ActiveAlert]) -> list[str]:
        """
        Builds the command delta for the current set of active alerts.

        The method compares the current alert commands with the previously
        active commands and returns only the commands needed to reflect
        the changed alert state on the Arduino side.

        :param alerts: currently active alerts
        :return: list of commands to send
        """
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
        """
        Builds the currently active command per warning type.

        Only active alerts without an end time are considered.

        :param alerts: alerts to map
        :return: mapping from warning key to Arduino command
        """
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
        """
        Returns the command indicating a disconnected web application.

        :return: Arduino command string
        """
        return ArduinoCommand.WEB_DISC.value

    def command_for_frontend_message(self, text: str) -> str | None:
        """
        Builds a frontend message command.

        Empty or whitespace-only messages are ignored.

        :param text: message text
        :return: formatted message command, or none if invalid
        """
        sanitized = " ".join(text.strip().split())
        if not sanitized:
            return None
        return f"MSG: {sanitized}"

    def command_for_test(self) -> str:
        """
        Returns the test command.

        :return: Arduino command string
        """
        return ArduinoCommand.TEST.value

    def command_for_reset_all(self) -> str:
        """
        Returns the reset command and clears tracked alert command state.

        :return: Arduino command string
        """
        self._active_commands_by_type.clear()
        return ArduinoCommand.RESET.value

    def _build_alert_command(self, alert: ActiveAlert) -> str | None:
        """
        Builds the Arduino command for a single active alert.

        The command depends on warning type, direction, and severity.

        :param alert: alert to convert
        :return: Arduino command string, or none if the alert cannot be mapped
        """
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
        """
        Returns the normalized warning key for an alert.

        The warning key is used to track active commands per warning type.

        :param alert: alert to inspect
        :return: normalized warning key, or none if unsupported
        """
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
        """
        Normalizes a warning type value to an uppercase string.

        :param warning_type: raw warning type value
        :return: normalized warning type string
        """
        if warning_type is None:
            return ""

        if hasattr(warning_type, "name"):
            return str(warning_type.name).upper()

        if hasattr(warning_type, "value"):
            return str(warning_type.value).upper()

        return str(warning_type).upper()

    @staticmethod
    def _normalize_direction(direction: object) -> str:
        """
        Normalizes an alert direction value.

        :param direction: raw direction value
        :return: normalized direction string
        """
        if direction is None:
            return ""
        return str(direction).strip().lower()

    @staticmethod
    def _normalize_severity(severity: object) -> str | None:
        """
        Maps a severity label to the Arduino severity suffix.

        :param severity: raw severity value
        :return: severity suffix as a string, or none if unsupported
        """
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