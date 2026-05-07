from __future__ import annotations

import asyncio
import logging
from contextlib import suppress

from app.adapters.ble.arduino_warning_mapper import ArduinoWarningMapper
from main.rpi.app.adapters.ble.ble_client import BleClimateClient
from app.adapters.ble.scanner import scan_for_climate_station
from app.adapters.db.alert_state_repo import AlertStateRepository
from app.adapters.db.measurement_repo import MeasurementRepository
from app.adapters.db.occupancy_repo import OccupancyRepository
from app.adapters.db.threshold_repo import ThresholdRepository
from app.config.settings import load_settings
from app.services.arduino_alert_service import ArduinoAlertService
from app.services.measurement_service import MeasurementService
from app.services.thresholds.alert_factory import AlertFactory
from app.services.thresholds.threshold_evaluator import ThresholdEvaluator
from app.services.thresholds.threshold_service import ThresholdService
from app.domain.models import TransientMeasurementBuffer

logger = logging.getLogger(__name__)


def configure_logging(log_level: str) -> None:
    logging.basicConfig(
        level=log_level,
        format="%(asctime)s | %(levelname)s | %(name)s | %(message)s",
    )


async def run() -> None:
    settings = load_settings()

    measurement_repository = MeasurementRepository(settings.database_path)
    occupancy_repository = OccupancyRepository(settings.database_path)
    threshold_repository = ThresholdRepository(settings.database_path)
    alert_state_repository = AlertStateRepository(settings.database_path)

    transient_measurement_buffer = TransientMeasurementBuffer(window_size=5)

    threshold_evaluator = ThresholdEvaluator()
    alert_factory = AlertFactory()

    threshold_service = ThresholdService(
        threshold_repository=threshold_repository,
        alert_state_repository=alert_state_repository,
        evaluator=threshold_evaluator,
        alert_factory=alert_factory,
        measurement_repository=measurement_repository,
        transient_measurement_buffer=transient_measurement_buffer,
    )

    ble_client: BleClimateClient | None = None
    measurement_service: MeasurementService | None = None

    async def on_measurement(measurement) -> None:
        if measurement_service is None:
            raise RuntimeError("MeasurementService is not initialized")
        await measurement_service.handle_measurement(measurement)

    ble_client = BleClimateClient(
        settings=settings,
        on_measurement=on_measurement,
        room_id=settings.room_id,
    )

    warning_mapper = ArduinoWarningMapper()

    arduino_alert_service = ArduinoAlertService(
        ble_client=ble_client,
        mapper=warning_mapper,
        alert_state_repository=alert_state_repository,
    )

    measurement_service = MeasurementService(
        measurement_repository=measurement_repository,
        occupancy_repository=occupancy_repository,
        threshold_service=threshold_service,
        arduino_alert_service=arduino_alert_service,
        transient_measurement_buffer=transient_measurement_buffer,
    )
    measurement_service.initialize()

    logger.info(
        "Starting Raspberry Pi service for room=%s rpi_id=%s",
        settings.room_id,
        settings.raspberry_pi_id,
    )

    while True:
        device = await scan_for_climate_station(settings, logger=logger)
        if device is None:
            logger.info(
                "No matching sensor found. Retrying in %s seconds.",
                settings.scan_retry_delay_seconds,
            )
            await asyncio.sleep(settings.scan_retry_delay_seconds)
            continue

        try:
            connected_device = await ble_client.connect(device)
            await ble_client.start_measurement_notifications()

            logger.info(
                "BLE pipeline is running for sensor %s (%s)",
                connected_device.sensor_id,
                connected_device.address,
            )

            while ble_client.client is not None and ble_client.client.is_connected:
                await asyncio.sleep(1)

            logger.warning("BLE connection lost. Restarting discovery loop.")
        except Exception:
            logger.exception("Unexpected error in BLE main loop")
        finally:
            if ble_client is not None:
                with suppress(Exception):
                    await ble_client.disconnect()

            await asyncio.sleep(settings.scan_retry_delay_seconds)


def main() -> None:
    settings = load_settings()
    configure_logging(settings.log_level)
    asyncio.run(run())


if __name__ == "__main__":
    main()