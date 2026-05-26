"""
Service for sending alert-related commands to Arduino devices.

This module converts active alerts into BLE commands and forwards them
to the connected Arduino device.
"""

from __future__ import annotations

import logging

from app.adapters.ble.command_builder import CommandBuilder
from app.adapters.ble.ble_client import BleClimateClient
from app.adapters.db.alert_state_repo import AlertStateRepository
from app.domain.models import ActiveAlert, WarningType

logger = logging.getLogger(__name__)


class ArduinoAlertService:
    """
    Service for synchronizing alert state with Arduino devices.

    The service maps active alert objects to BLE commands and sends them
    through the configured BLE client.
    """

    def __init__(
        self,
        ble_client: BleClimateClient,
        mapper: CommandBuilder | None = None,
        alert_state_repository: AlertStateRepository | None = None,
    ) -> None:
        """
        Creates a new Arduino alert service instance.

        :param ble_client: BLE client used for command transmission
        :param mapper: command builder for alert and control messages
        :param alert_state_repository: repository for loading active alerts by room
        """
        self.ble_client = ble_client
        self.mapper = mapper or CommandBuilder()
        self.alert_state_repository = alert_state_repository

    async def sync_active_alerts(self, alerts: list[ActiveAlert]) -> list[str]:
        """
        Sends the commands for a list of active alerts to Arduino.

        :param alerts: list of active alerts to synchronize
        :return: list of sent command strings
        """
        commands = self.mapper.commands_for_active_alerts(alerts)

        for command in commands:
            await self.ble_client.send_command(command)
            logger.info("Sent Arduino alert command: %s", command)

        return commands

    async def sync_room_alerts(self, room_id: str) -> list[str]:
        """
        Sends all active alerts for a specific room to Arduino.

        :param room_id: room identifier
        :return: list of sent command strings
        """
        if self.alert_state_repository is None:
            raise RuntimeError(
                "sync_room_alerts requires an AlertStateRepository in ArduinoAlertService"
            )

        alerts = self._load_active_alerts_for_room(room_id)
        return await self.sync_active_alerts(alerts)

    async def send_test(self) -> None:
        """
        Sends a test command to the Arduino device.
        """
        command = self.mapper.command_for_test()
        await self.ble_client.send_command(command)
        logger.info("Sent Arduino test command")

    async def send_webapp_disconnected(self) -> None:
        """
        Sends a notification that the web application connection was lost.
        """
        command = self.mapper.command_for_webapp_disconnected()
        await self.ble_client.send_command(command)
        logger.warning("Sent Arduino webapp disconnected command")

    async def send_frontend_message(self, text: str) -> bool:
        """
        Sends a free-form frontend message to Arduino.

        If the message cannot be converted into a valid command, nothing is sent.

        :param text: frontend message text
        :return: true if a command was sent, otherwise false
        """
        command = self.mapper.command_for_frontend_message(text)
        if command is None:
            return False

        await self.ble_client.send_command(command)
        logger.info("Sent Arduino frontend message: %s", command)
        return True

    async def reset_all(self) -> None:
        """
        Sends the reset-all command to Arduino.
        """
        command = self.mapper.command_for_reset_all()
        await self.ble_client.send_command(command)
        logger.info("Sent Arduino reset-all command")

    def _load_active_alerts_for_room(self, room_id: str) -> list[ActiveAlert]:
        """
        Loads all currently active alerts for a room.

        Only alerts without an end time are considered active.

        :param room_id: room identifier
        :return: list of active alerts for the room
        """
        alert_repo = self.alert_state_repository
        assert alert_repo is not None

        alerts: list[ActiveAlert] = []

        for warning_type in (
            WarningType.TEMPERATURE,
            WarningType.HUMIDITY,
            WarningType.AIR_QUALITY,
        ):
            alert = alert_repo.get_alert(room_id, warning_type)
            if alert is not None and getattr(alert, "end_time", None) is None:
                alerts.append(alert)

        return alerts