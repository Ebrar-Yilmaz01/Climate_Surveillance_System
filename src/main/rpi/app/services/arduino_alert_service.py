from __future__ import annotations

import logging

from app.adapters.ble.arduino_warning_mapper import ArduinoWarningMapper
from main.rpi.app.adapters.ble.ble_client import BleClimateClient
from app.adapters.db.alert_state_repo import AlertStateRepository
from app.domain.models import ActiveAlert, WarningType

logger = logging.getLogger(__name__)


class ArduinoAlertService:
    def __init__(
        self,
        ble_client: BleClimateClient,
        mapper: ArduinoWarningMapper | None = None,
        alert_state_repository: AlertStateRepository | None = None,
    ) -> None:
        self.ble_client = ble_client
        self.mapper = mapper or ArduinoWarningMapper()
        self.alert_state_repository = alert_state_repository

    async def sync_active_alerts(self, alerts: list[ActiveAlert]) -> list[str]:
        commands = self.mapper.commands_for_active_alerts(alerts)

        for command in commands:
            await self.ble_client.send_command(command)
            logger.info("Sent Arduino alert command: %s", command)

        return commands

    async def sync_room_alerts(self, room_id: str) -> list[str]:
        if self.alert_state_repository is None:
            raise RuntimeError(
                "sync_room_alerts requires an AlertStateRepository in ArduinoAlertService"
            )

        alerts = self._load_active_alerts_for_room(room_id)
        return await self.sync_active_alerts(alerts)

    async def send_test(self) -> None:
        command = self.mapper.command_for_test()
        await self.ble_client.send_command(command)
        logger.info("Sent Arduino test command")

    async def send_webapp_disconnected(self) -> None:
        command = self.mapper.command_for_webapp_disconnected()
        await self.ble_client.send_command(command)
        logger.warning("Sent Arduino webapp disconnected command")

    async def send_frontend_message(self, text: str) -> bool:
        command = self.mapper.command_for_frontend_message(text)
        if command is None:
            return False

        await self.ble_client.send_command(command)
        logger.info("Sent Arduino frontend message: %s", command)
        return True

    async def reset_all(self) -> None:
        command = self.mapper.command_for_reset_all()
        await self.ble_client.send_command(command)
        logger.info("Sent Arduino reset-all command")

    def _load_active_alerts_for_room(self, room_id: str) -> list[ActiveAlert]:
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