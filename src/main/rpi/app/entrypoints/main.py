from __future__ import annotations

import asyncio
import logging
from contextlib import suppress

from app.adapters.ble.client import BleClimateClient
from app.adapters.db.repo import SQLiteRepository
from app.config.settings import load_settings
from app.services.ingest_service import IngestService


def configure_logging(log_level: str) -> None:
    logging.basicConfig(
        level=log_level,
        format="%(asctime)s | %(levelname)s | %(name)s | %(message)s",
    )


async def run() -> None:
    settings = load_settings()
    logger = logging.getLogger(__name__)

    if not settings.allowed_sensor_ids:
        raise RuntimeError("No allowed sensor IDs configured. Set them in conf.yaml or ALLOWED_SENSOR_IDS.")

    repository = SQLiteRepository(settings.db_path)
    ingest_service = IngestService(repository)
    ingest_service.initialize()

    ble_client = BleClimateClient(
        allowed_sensor_ids=settings.allowed_sensor_ids,
        room_id=settings.room_id,
        on_measurement=ingest_service.handle_measurement,
    )

    logger.info(
        "Starting Raspberry Pi service for room=%s rpi_id=%s",
        settings.room_id,
        settings.raspberry_pi_id,
    )

    while True:
        device = await ble_client.scan_for_sensor()
        if device is None:
            logger.info(
                "No matching sensor found. Retrying in %s seconds.",
                settings.scan_retry_delay_seconds,
            )
            await asyncio.sleep(settings.scan_retry_delay_seconds)
            continue

        try:
            await ble_client.connect(device)
            await ble_client.start_measurement_notifications()
            logger.info("BLE pipeline is running for sensor %s", device.sensor_id)

            while ble_client.client is not None and ble_client.client.is_connected:
                await asyncio.sleep(1)

            logger.warning("BLE connection lost. Restarting discovery loop.")
        except Exception:
            logger.exception("Unexpected error in BLE main loop")
        finally:
            with suppress(Exception):
                await ble_client.disconnect()

            await asyncio.sleep(settings.scan_retry_delay_seconds)


def main() -> None:
    settings = load_settings()
    configure_logging(settings.log_level)
    asyncio.run(run())


if __name__ == "__main__":
    main()