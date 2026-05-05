from __future__ import annotations

import asyncio
import logging

from main.rpi.app.adapters.ble.ble_client import BleClimateClient
from app.adapters.ble.scanner import scan_for_climate_station
from app.config.settings import load_settings


async def main() -> None:
    logging.basicConfig(
        level=logging.INFO,
        format="%(asctime)s %(levelname)s %(name)s: %(message)s",
    )
    logger = logging.getLogger("ble_smoketest")

    settings = load_settings("conf.yaml")
    logger.info("Loaded settings for room %s on %s", settings.room_id, settings.raspberry_pi_id)

    measurement_received = asyncio.Event()
    received_measurement = None

    async def on_measurement(measurement) -> None:
        nonlocal received_measurement
        received_measurement = measurement
        logger.info("Measurement received: %s", measurement)
        measurement_received.set()

    logger.info("Starting BLE scan...")
    device = await scan_for_climate_station(
        settings=settings,
        timeout_seconds=settings.ble_scan_timeout_seconds,
        logger=logger,
    )

    if device is None:
        logger.error("No matching BLE device found.")
        return

    logger.info("Found BLE device: %s (%s)", device.name, device.address)

    client = BleClimateClient(
        settings=settings,
        on_measurement=on_measurement,
        room_id=settings.room_id,
    )

    try:
        device_info = await client.connect(device)
        logger.info("Connected to device: %s", device_info)

        await client.start_measurement_notifications()
        logger.info("Waiting for first measurement notification...")

        await asyncio.wait_for(
            measurement_received.wait(),
            timeout=settings.aggregation_measurement_interval_seconds + 15,
        )

        logger.info("First measurement successfully received.")
        logger.info("Sending LED_RED command...")
        await client.send_command(settings.command_led_red)
        logger.info("LED_RED command sent successfully.")

    except asyncio.TimeoutError:
        logger.error("Timed out while waiting for the first measurement notification.")
    except Exception:
        logger.exception("BLE smoke test failed")
    finally:
        try:
            await client.disconnect()
        except Exception:
            logger.exception("Failed to disconnect cleanly")


if __name__ == "__main__":
    asyncio.run(main())