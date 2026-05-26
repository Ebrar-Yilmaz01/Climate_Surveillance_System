"""
Service for forwarding hint messages to Arduino devices.

This service acts as a thin wrapper around the BLE client and is used
to send user- or system-generated hints to the connected Arduino side.
"""

from __future__ import annotations

import logging

from app.domain.models import HintMessage
from app.adapters.ble.ble_client import BleClimateClient

logger = logging.getLogger(__name__)


class ArduinoHintService:
    """
    Service for sending hint messages over the BLE connection.

    The service delegates the actual transport to the BLE client and
    keeps the hint forwarding logic isolated from the rest of the app.
    """

    def __init__(self, ble_client: BleClimateClient) -> None:
        """
        Creates a new Arduino hint service instance.

        :param ble_client: BLE client used for communication with Arduino
        """
        self.ble_client = ble_client

    async def send_hint(self, hint: HintMessage) -> bool:
        """
        Sends a hint message to the Arduino device.

        :param hint: hint message to forward
        :return: true if the hint was sent successfully, otherwise false
        """
        logger.info(
            "Sending hint to Arduino: sensor_id=%s room_id=%s code=%s",
            hint.sensor_id,
            hint.room_id,
            hint.code,
        )

        return await self.ble_client.send_hint_message(hint.text)