from __future__ import annotations

import logging

from app.domain.models import HintMessage
from app.adapters.ble.ble_client import BleClimateClient

logger = logging.getLogger(__name__)


class ArduinoHintService:
    def __init__(self, ble_client: BleClimateClient) -> None:
        self.ble_client = ble_client

    async def send_hint(self, hint: HintMessage) -> bool:
        logger.info(
            "Sending hint to Arduino: sensor_id=%s room_id=%s code=%s",
            hint.sensor_id,
            hint.room_id,
            hint.code,
        )

        return await self.ble_client.send_hint_message(hint.text)