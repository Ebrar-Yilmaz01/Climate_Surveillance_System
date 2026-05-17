from __future__ import annotations

import asyncio
import logging

from bleak import BleakScanner
from bleak.backends.device import BLEDevice
from bleak.backends.scanner import AdvertisementData

from app.config.settings import Settings


async def scan_for_climate_station(
    settings: Settings,
    timeout_seconds: float | None = None,
    logger: logging.Logger | None = None,
) -> BLEDevice | None:
    """Scans for the configured ClimateStation and returns the matching BLE device."""
    target_name = settings.ble_device_name
    logger = logger or logging.getLogger(__name__)
    scan_timeout = timeout_seconds or settings.ble_scan_timeout_seconds

    logger.info(
        "Scanning for BLE device '%s' (timeout=%s seconds)...",
        target_name,
        scan_timeout,
    )

    found_device: BLEDevice | None = None
    stop_event = asyncio.Event()

    def detection_callback(device: BLEDevice, advertisement_data: AdvertisementData) -> None:
        nonlocal found_device

        if device.name == target_name:
            found_device = device
            logger.info(
                "ClimateStation found: %s (%s, RSSI=%s)",
                device.name,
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
        logger.warning("No ClimateStation found within %s seconds", scan_timeout)
        return None
    finally:
        await scanner.stop()


async def main() -> None:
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