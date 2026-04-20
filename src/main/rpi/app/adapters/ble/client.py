from __future__ import annotations

import logging
from collections.abc import Awaitable, Callable

from bleak import BleakClient, BleakScanner

from app.adapters.ble.constants import (
    BLE_CONNECT_TIMEOUT_SECONDS,
    BLE_SCAN_TIMEOUT_SECONDS,
    MEASUREMENT_CHARACTERISTIC_UUID,
    SENSOR_NAME_PREFIX,
    SERVICE_UUID,
    WARNING_CHARACTERISTIC_UUID,
)
from app.adapters.ble.payload_decoder import PayloadDecodeError, decode_measurement_payload
from app.domain.models import BleDeviceInfo, Measurement, WarningState

logger = logging.getLogger(__name__)
MeasurementHandler = Callable[[Measurement], Awaitable[None]]


class BleClimateClient:
    def __init__(
        self,
        allowed_sensor_ids: set[str],
        room_id: str | None,
        on_measurement: MeasurementHandler,
    ) -> None:
        self.allowed_sensor_ids = allowed_sensor_ids
        self.room_id = room_id
        self.on_measurement = on_measurement
        self.client: BleakClient | None = None

    async def scan_for_sensor(self) -> BleDeviceInfo | None:
        devices = await BleakScanner.discover(timeout=BLE_SCAN_TIMEOUT_SECONDS)

        for device in devices:
            name = device.name or device.metadata.get("local_name")
            if not name:
                continue

            if not name.startswith(SENSOR_NAME_PREFIX):
                continue

            sensor_id = name.removeprefix(SENSOR_NAME_PREFIX)
            if sensor_id not in self.allowed_sensor_ids:
                logger.info("Ignoring discovered sensor %s because it is not assigned to this Pi", sensor_id)
                continue

            logger.info("Found matching sensor %s at %s", sensor_id, device.address)
            return BleDeviceInfo(
                address=device.address,
                name=name,
                sensor_id=sensor_id,
                rssi=getattr(device, "rssi", None),
            )

        return None

    async def connect(self, device: BleDeviceInfo) -> None:
        logger.info("Connecting to sensor %s at %s", device.sensor_id, device.address)
        self.client = BleakClient(device.address, timeout=BLE_CONNECT_TIMEOUT_SECONDS)
        await self.client.connect()

        services = self.client.services
        if SERVICE_UUID not in [service.uuid for service in services]:
            raise RuntimeError(f"Expected BLE service {SERVICE_UUID} not found")

        logger.info("Connected to %s", device.sensor_id)

    async def start_measurement_notifications(self) -> None:
        if self.client is None:
            raise RuntimeError("BLE client is not connected")

        await self.client.start_notify(MEASUREMENT_CHARACTERISTIC_UUID, self._notification_handler)
        logger.info("Subscribed to measurement notifications")

    async def send_warning_state(self, warning: WarningState) -> None:
        if self.client is None:
            raise RuntimeError("BLE client is not connected")

        payload = (
            "{"
            f"\"active\": {str(warning.active).lower()}, "
            f"\"warning_type\": \"{warning.warning_type.value}\", "
            f"\"message\": {repr(warning.message) if warning.message is not None else 'null'}"
            "}"
        ).encode("utf-8")

        await self.client.write_gatt_char(WARNING_CHARACTERISTIC_UUID, payload, response=True)
        logger.info("Sent warning state to sensor")

    async def disconnect(self) -> None:
        if self.client is not None:
            await self.client.disconnect()
            logger.info("Disconnected BLE client")
            self.client = None

    async def _notification_handler(self, _: str, data: bytearray) -> None:
        try:
            measurement = decode_measurement_payload(bytes(data), room_id=self.room_id)
        except PayloadDecodeError:
            logger.exception("Failed to decode measurement payload")
            return

        logger.info(
            "Received measurement from %s: temp=%s humidity=%s air_quality=%s",
            measurement.sensor_id,
            measurement.temperature,
            measurement.humidity,
            measurement.air_quality,
        )
        await self.on_measurement(measurement)