"""
BLE client for communicating with climate sensor stations.

This module manages BLE connection setup, characteristic validation,
measurement notification handling, and command transmission to the
connected device.
"""

from __future__ import annotations

import asyncio
import logging
from collections.abc import Awaitable, Callable

from bleak import BleakClient
from bleak.backends.device import BLEDevice

from app.adapters.ble.payload_decoder import (
    PayloadDecodeError,
    decode_measurement_payload,
)
from app.config.settings import Settings
from app.domain.models import BleDeviceInfo, Measurement

logger = logging.getLogger(__name__)

MeasurementHandler = Callable[[Measurement], Awaitable[None]]

ARDUINO_COMMAND_CHAR_LIMIT = 40


class BleClimateClient:
    """
    BLE client for receiving measurements and sending commands.

    The client validates the expected BLE service layout, subscribes to
    measurement notifications, decodes incoming payloads, and forwards
    valid measurements to the configured handler.
    """

    def __init__(
        self,
        settings: Settings,
        on_measurement: MeasurementHandler,
        room_id: str | None = None,
        allowed_sensor_ids: set[str] | None = None,
    ) -> None:
        """
        Creates a new BLE climate client instance.

        :param settings: runtime settings for BLE communication
        :param on_measurement: async callback for decoded measurements
        :param room_id: optional room identifier override
        :param allowed_sensor_ids: optional set of allowed sensor station ids
        """
        self.settings = settings
        self.room_id = room_id or settings.room_id
        self.on_measurement = on_measurement
        self.allowed_sensor_ids: set[str] = set(allowed_sensor_ids or set())
        self.client: BleakClient | None = None
        self.connected_device: BleDeviceInfo | None = None

    async def connect(
        self,
        ble_device: BLEDevice,
        sensor_id: str | None = None,
    ) -> BleDeviceInfo:
        """
        Connects to a BLE device and validates the required service layout.

        The method ensures that the expected BLE service and both required
        characteristics are available before the connection is considered ready.

        :param ble_device: discovered BLE device to connect to
        :param sensor_id: assigned sensor station identifier
        :return: information about the connected BLE device
        """
        logger.info(
            "Starting BLE connection attempt device_name=%s address=%s rssi=%s room=%s",
            ble_device.name,
            ble_device.address,
            getattr(ble_device, "rssi", None),
            self.room_id,
        )

        if sensor_id is None or not str(sensor_id).strip():
            logger.error(
                "BLE connection aborted for address=%s because assigned sensor_id is missing",
                ble_device.address,
            )
            raise RuntimeError("Missing assigned sensor_id for BLE device connection")

        normalized_sensor_id = str(sensor_id).strip()

        client = BleakClient(
            ble_device,
            timeout=self.settings.ble_connect_timeout_seconds,
        )

        try:
            await client.connect()
            logger.info(
                "BLE transport connected device_name=%s address=%s assigned_sensor_id=%s",
                ble_device.name,
                ble_device.address,
                normalized_sensor_id,
            )
        except Exception:
            logger.exception(
                "BLE connection attempt failed device_name=%s address=%s assigned_sensor_id=%s",
                ble_device.name,
                ble_device.address,
                normalized_sensor_id,
            )
            raise

        try:
            services = client.services
            if services is None:
                logger.error(
                    "BLE service discovery returned no services address=%s",
                    ble_device.address,
                )
                await client.disconnect()
                raise RuntimeError("BLE service discovery returned no services")

            service_uuids = {service.uuid.lower() for service in services}
            logger.debug(
                "Discovered %s BLE services for address=%s: %s",
                len(service_uuids),
                ble_device.address,
                sorted(service_uuids),
            )

            if self.settings.ble_service_uuid.lower() not in service_uuids:
                logger.error(
                    "Expected BLE service missing address=%s expected_service=%s",
                    ble_device.address,
                    self.settings.ble_service_uuid,
                )
                await client.disconnect()
                raise RuntimeError(
                    f"Expected BLE service {self.settings.ble_service_uuid} not found"
                )

            characteristic_uuids = {
                characteristic.uuid.lower()
                for service in services
                for characteristic in service.characteristics
            }
            logger.debug(
                "Discovered %s BLE characteristics for address=%s",
                len(characteristic_uuids),
                ble_device.address,
            )

            if self.settings.ble_data_characteristic_uuid.lower() not in characteristic_uuids:
                logger.error(
                    "Measurement characteristic missing address=%s expected_char=%s",
                    ble_device.address,
                    self.settings.ble_data_characteristic_uuid,
                )
                await client.disconnect()
                raise RuntimeError(
                    "Measurement characteristic "
                    f"{self.settings.ble_data_characteristic_uuid} not found"
                )

            if self.settings.ble_command_characteristic_uuid.lower() not in characteristic_uuids:
                logger.error(
                    "Command characteristic missing address=%s expected_char=%s",
                    ble_device.address,
                    self.settings.ble_command_characteristic_uuid,
                )
                await client.disconnect()
                raise RuntimeError(
                    "Command characteristic "
                    f"{self.settings.ble_command_characteristic_uuid} not found"
                )

        except Exception:
            logger.exception(
                "BLE service/characteristic validation failed address=%s assigned_sensor_id=%s",
                ble_device.address,
                normalized_sensor_id,
            )
            raise

        self.client = client
        self.connected_device = BleDeviceInfo(
            address=ble_device.address,
            name=ble_device.name or self.settings.ble_device_name,
            sensor_id=normalized_sensor_id,
            rssi=getattr(ble_device, "rssi", None),
        )

        logger.info(
            "BLE connection ready device_name=%s address=%s assigned_sensor_id=%s",
            self.connected_device.name,
            self.connected_device.address,
            self.connected_device.sensor_id,
        )

        return self.connected_device

    async def start_measurement_notifications(self) -> None:
        """
        Subscribes to BLE notifications for incoming measurement data.

        :raises RuntimeError: if the BLE client is not connected
        """
        if self.client is None or self.connected_device is None:
            logger.error("Cannot subscribe to BLE notifications because client is not connected")
            raise RuntimeError("BLE client is not connected")

        logger.info(
            "Subscribing to BLE notifications address=%s characteristic=%s",
            self.connected_device.address,
            self.settings.ble_data_characteristic_uuid,
        )

        try:
            await self.client.start_notify(
                self.settings.ble_data_characteristic_uuid,
                self._notification_handler,
            )
        except Exception:
            logger.exception(
                "Failed to subscribe to BLE notifications address=%s characteristic=%s",
                self.connected_device.address,
                self.settings.ble_data_characteristic_uuid,
            )
            raise

        logger.info(
            "Subscribed to BLE notifications address=%s characteristic=%s",
            self.connected_device.address,
            self.settings.ble_data_characteristic_uuid,
        )

    async def send_command(self, command: str) -> None:
        """
        Sends a command to the BLE command characteristic.

        The command is normalized and validated before transmission.

        :param command: command string to send
        :raises RuntimeError: if the BLE client is not connected
        :raises ValueError: if the command is empty or exceeds the Arduino limit
        """
        if self.client is None or self.connected_device is None:
            logger.error("Cannot send BLE command because client is not connected")
            raise RuntimeError("BLE client is not connected")

        normalized_command = self._normalize_command(command)
        payload = normalized_command.encode(self.settings.payload_encoding)

        logger.info(
            "Sending BLE command address=%s characteristic=%s bytes=%s command=%s",
            self.connected_device.address,
            self.settings.ble_command_characteristic_uuid,
            len(payload),
            normalized_command,
        )

        try:
            await self.client.write_gatt_char(
                self.settings.ble_command_characteristic_uuid,
                payload,
                response=True,
            )
        except Exception:
            logger.exception(
                "Failed to send BLE command address=%s command=%s",
                self.connected_device.address,
                normalized_command,
            )
            raise

        logger.info(
            "Sent BLE command successfully address=%s command=%s",
            self.connected_device.address,
            normalized_command,
        )

    async def send_hint_message(self, text: str) -> bool:
        """
        Sends a formatted hint message to the connected BLE device.

        :param text: hint text to send
        :return: true if a message was sent, otherwise false
        """
        command = self._build_msg_command(text)
        if command is None:
            logger.warning("Skipped BLE hint message because text was empty after sanitizing")
            return False

        await self.send_command(command)
        logger.info("Sent BLE hint message command=%s", command)
        return True

    async def disconnect(self) -> None:
        """
        Disconnects the current BLE connection and clears client state.
        """
        if self.client is None:
            logger.debug("Disconnect requested but BLE client is already disconnected")
            return

        address = self.connected_device.address if self.connected_device else None
        sensor_id = self.connected_device.sensor_id if self.connected_device else None

        logger.info(
            "Disconnecting BLE client address=%s sensor_id=%s",
            address,
            sensor_id,
        )

        try:
            await self.client.disconnect()
            logger.info(
                "Disconnected BLE client address=%s sensor_id=%s",
                address,
                sensor_id,
            )
        except (EOFError, asyncio.CancelledError):
            logger.info(
                "BLE disconnect interrupted during shutdown address=%s sensor_id=%s",
                address,
                sensor_id,
            )
        except Exception:
            logger.exception(
                "BLE disconnect failed address=%s sensor_id=%s",
                address,
                sensor_id,
            )
            raise
        finally:
            self.client = None
            self.connected_device = None

    async def _notification_handler(self, _: int, data: bytearray) -> None:
        """
        Handles incoming BLE notifications and forwards valid measurements.

        Incoming payloads are decoded, validated against the current device
        and assignment state, and then passed to the configured measurement handler.

        :param _: notification sender handle
        :param data: raw BLE notification payload
        """
        if self.connected_device is None:
            logger.warning("Received BLE notification without connected device context")
            return

        logger.debug(
            "Received BLE notification address=%s bytes=%s raw=%s",
            self.connected_device.address,
            len(data),
            bytes(data),
        )

        try:
            measurement = decode_measurement_payload(
                bytes(data),
                sensor_id=self.connected_device.sensor_id,
                room_id=self.room_id,
            )
        except PayloadDecodeError:
            logger.exception(
                "Failed to decode BLE measurement payload address=%s bytes=%s",
                self.connected_device.address,
                len(data),
            )
            return

        if self.allowed_sensor_ids and measurement.sensor_id not in self.allowed_sensor_ids:
            logger.warning(
                "Ignoring BLE measurement from unassigned sensor station sensor_id=%s allowed=%s",
                measurement.sensor_id,
                sorted(self.allowed_sensor_ids),
            )
            return

        if measurement.sensor_id != self.connected_device.sensor_id:
            logger.warning(
                "Ignoring BLE measurement with mismatched sensor_id=%s expected=%s",
                measurement.sensor_id,
                self.connected_device.sensor_id,
            )
            return

        logger.info(
            "Received BLE measurement sensor_id=%s room=%s temp=%s humidity=%s air_quality=%s",
            measurement.sensor_id,
            measurement.room_id,
            measurement.temperature,
            measurement.humidity,
            measurement.air_quality,
        )

        try:
            await self.on_measurement(measurement)
        except Exception:
            logger.exception(
                "Measurement handler failed for sensor_id=%s room=%s",
                measurement.sensor_id,
                measurement.room_id,
            )
            raise

    def _normalize_command(self, command: str) -> str:
        """
        Normalizes and validates an outgoing BLE command.

        Empty commands are rejected. Commands exceeding the Arduino byte
        limit are rejected as well.

        :param command: raw command string
        :return: normalized command string
        :raises ValueError: if the command is invalid
        """
        normalized = " ".join(command.strip().split())
        if not normalized:
            raise ValueError("BLE command must not be empty")

        encoded = normalized.encode(self.settings.payload_encoding)
        if len(encoded) > ARDUINO_COMMAND_CHAR_LIMIT:
            logger.error(
                "BLE command exceeds Arduino limit bytes=%s limit=%s command=%r",
                len(encoded),
                ARDUINO_COMMAND_CHAR_LIMIT,
                normalized,
            )
            raise ValueError(
                f"BLE command exceeds Arduino limit of {ARDUINO_COMMAND_CHAR_LIMIT} bytes: "
                f"{normalized!r}"
            )

        return normalized

    def _build_msg_command(self, text: str) -> str | None:
        """
        Builds a BLE message command from free-form text.

        The text is sanitized and truncated if necessary so the final command
        fits into the Arduino command size limit.

        :param text: raw message text
        :return: formatted message command, or none if no valid text remains
        """
        sanitized = " ".join(text.strip().split())
        if not sanitized:
            return None

        prefix = "MSG: "
        max_text_bytes = ARDUINO_COMMAND_CHAR_LIMIT - len(
            prefix.encode(self.settings.payload_encoding)
        )

        encoded_text = sanitized.encode(self.settings.payload_encoding)
        if len(encoded_text) <= max_text_bytes:
            return f"{prefix}{sanitized}"

        truncated = encoded_text[:max_text_bytes].decode(
            self.settings.payload_encoding,
            errors="ignore",
        ).rstrip()

        if not truncated:
            logger.warning("Hint message became empty after BLE truncation")
            return None

        logger.info(
            "Truncated BLE hint message original_bytes=%s max_text_bytes=%s",
            len(encoded_text),
            max_text_bytes,
        )
        return f"{prefix}{truncated}"