from __future__ import annotations

import logging
from collections.abc import Awaitable, Callable

from bleak import BleakClient
from bleak.backends.device import BLEDevice

from app.adapters.ble.payload_decoder import (
    PayloadDecodeError,
    decode_measurement_payload,
)
from app.config.settings import Settings
from app.domain.models import BleDeviceInfo, Measurement, HintMessage

logger = logging.getLogger(__name__)

MeasurementHandler = Callable[[Measurement], Awaitable[None]]


class BleClimateClient:
    def __init__(
        self,
        settings: Settings,
        on_measurement: MeasurementHandler,
        room_id: str | None = None,
    ) -> None:
        self.settings = settings
        self.room_id = room_id or settings.room_id
        self.on_measurement = on_measurement
        self.client: BleakClient | None = None
        self.connected_device: BleDeviceInfo | None = None

    async def connect(
        self,
        ble_device: BLEDevice,
        sensor_id: str | None = None,
    ) -> BleDeviceInfo:
        logger.info("Connecting to BLE device %s (%s)", ble_device.name, ble_device.address)

        client = BleakClient(
            ble_device,
            timeout=self.settings.ble_connect_timeout_seconds,
        )

        await client.connect()

        services = client.services
        if services is None:
            await client.disconnect()
            raise RuntimeError("BLE service discovery returned no services")

        service_uuids = {service.uuid.lower() for service in services}
        if self.settings.ble_service_uuid.lower() not in service_uuids:
            await client.disconnect()
            raise RuntimeError(
                f"Expected BLE service {self.settings.ble_service_uuid} not found"
            )

        characteristic_uuids = {
            characteristic.uuid.lower()
            for service in services
            for characteristic in service.characteristics
        }

        if self.settings.ble_data_characteristic_uuid.lower() not in characteristic_uuids:
            await client.disconnect()
            raise RuntimeError(
                "Measurement characteristic "
                f"{self.settings.ble_data_characteristic_uuid} not found"
            )

        if self.settings.ble_command_characteristic_uuid.lower() not in characteristic_uuids:
            await client.disconnect()
            raise RuntimeError(
                "Command characteristic "
                f"{self.settings.ble_command_characteristic_uuid} not found"
            )

        self.client = client
        self.connected_device = BleDeviceInfo(
            address=ble_device.address,
            name=ble_device.name or self.settings.ble_device_name,
            sensor_id=sensor_id or (ble_device.name or self.settings.ble_device_name),
            rssi=getattr(ble_device, "rssi", None),
        )

        logger.info("Connected to %s", self.connected_device.name)
        return self.connected_device

    async def start_measurement_notifications(self) -> None:
        if self.client is None or self.connected_device is None:
            raise RuntimeError("BLE client is not connected")

        await self.client.start_notify(
            self.settings.ble_data_characteristic_uuid,
            self._notification_handler,
        )
        logger.info("Subscribed to measurement notifications")

    async def send_command(self, command: str) -> None:
        if self.client is None:
            raise RuntimeError("BLE client is not connected")

        payload = command.encode(self.settings.payload_encoding)
        await self.client.write_gatt_char(
            self.settings.ble_command_characteristic_uuid,
            payload,
            response=True,
        )
        logger.info("Sent BLE command: %s", command)

    async def send_hint(self, hint: HintMessage) -> None:
        if self.client is None:
            raise RuntimeError("BLE client is not connected")

        expires_at = hint.expires_at.isoformat() if hint.expires_at else ""
        sensor_id = hint.sensor_id or ""
        room_id = hint.room_id or ""
        severity = hint.severity or ""

        command = (
            f"HINT|{sensor_id}|{room_id}|{hint.code}|{severity}|"
            f"{expires_at}|{hint.text}"
        )

        payload = command.encode(self.settings.payload_encoding)
        await self.client.write_gatt_char(
            self.settings.ble_command_characteristic_uuid,
            payload,
            response=True,
        )

        logger.info(
            "Sent BLE hint: sensor_id=%s room_id=%s code=%s severity=%s",
            hint.sensor_id,
            hint.room_id,
            hint.code,
            hint.severity,
        )

    async def disconnect(self) -> None:
        if self.client is not None:
            await self.client.disconnect()
            logger.info("Disconnected BLE client")

        self.client = None
        self.connected_device = None

    async def _notification_handler(self, _: int, data: bytearray) -> None:
        if self.connected_device is None:
            logger.warning("Received notification without connected device context")
            return

        try:
            measurement = decode_measurement_payload(
                bytes(data),
                sensor_id=self.connected_device.sensor_id or self.settings.ble_device_name,
                room_id=self.room_id,
            )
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