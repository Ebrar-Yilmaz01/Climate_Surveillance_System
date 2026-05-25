"""
BLE scanner for locating ClimateStation devices.

This module scans for BLE advertisements that match the configured
service UUID and optionally filters by allowed sensor station IDs.
"""

from __future__ import annotations

import asyncio
import logging

from bleak import BleakScanner
from bleak.backends.device import BLEDevice
from bleak.backends.scanner import AdvertisementData

from app.config.settings import Settings


async def scan_for_climate_station(
    settings: Settings,
    allowed_sensor_ids: set[str] | None = None,
    timeout_seconds: float | None = None,
    logger: logging.Logger | None = None,
) -> BLEDevice | None:
    """
    Scans for an allowed ClimateStation BLE device and returns the first match.

    The scanner only accepts devices that advertise the expected service UUID.
    If a set of allowed sensor IDs is provided, only devices with matching
    names are considered valid.

    :param settings: runtime settings with BLE scan configuration
    :param allowed_sensor_ids: optional set of allowed station identifiers
    :param timeout_seconds: optional custom scan timeout
    :param logger: optional logger instance
    :return: matching BLE device, or none if no valid device was found
    """
    logger = logger or logging.getLogger(__name__)
    scan_timeout = timeout_seconds or settings.ble_scan_timeout_seconds
    allowed_ids = {
        sensor_id.strip()
        for sensor_id in (allowed_sensor_ids or set())
        if sensor_id and sensor_id.strip()
    }
    expected_service_uuid = settings.ble_service_uuid.lower()

    logger.info(
        "Scanning for allowed BLE sensor stations %s (timeout=%s seconds)...",
        sorted(allowed_ids) if allowed_ids else "ANY",
        scan_timeout,
    )

    found_device: BLEDevice | None = None
    stop_event = asyncio.Event()

    def detection_callback(device: BLEDevice, advertisement_data: AdvertisementData) -> None:
        """
        Handles BLE advertisements and stops at the first valid match.

        :param device: discovered BLE device
        :param advertisement_data: advertisement payload from the device
        """
        nonlocal found_device

        device_name = (device.name or "").strip()
        advertised_service_uuids = {
            str(uuid).lower() for uuid in (advertisement_data.service_uuids or [])
        }

        if expected_service_uuid not in advertised_service_uuids:
            return

        if not device_name:
            return

        if allowed_ids and device_name not in allowed_ids:
            logger.debug(
                "Ignoring BLE device %s (%s): not in allowed sensor IDs %s",
                device_name,
                device.address,
                sorted(allowed_ids),
            )
            return

        found_device = device
        logger.info(
            "Allowed ClimateStation found: %s (%s, RSSI=%s)",
            device_name,
            device.address,
            advertisement_data.rssi,
        )
        stop_event.set()

    scanner = BleakScanner(detection_callback)

    try:
        await scanner.start()
        await asyncio.wait_for(stop_event.wait(), timeout=scan_timeout)
        return found_device
    except asyncio.TimeoutError:
        logger.warning(
            "No allowed ClimateStation found within %s seconds (allowed=%s)",
            scan_timeout,
            sorted(allowed_ids) if allowed_ids else "ANY",
        )
        return None
    finally:
        await scanner.stop()


async def main() -> None:
    """
    Small standalone entrypoint for testing the BLE scanner manually.
    """
    logging.basicConfig(level=logging.INFO)

    from app.config.settings import load_settings

    settings = load_settings()
    device = await scan_for_climate_station(settings)

    if device:
        print(f"✅ ClimateStation ready: {device.name} ({device.address})")
    else:
        print("❌ No ClimateStation found")


if __name__ == "__main__":
    asyncio.run(main())