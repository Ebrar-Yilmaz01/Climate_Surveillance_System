import asyncio
import logging
from typing import Optional
from bleak import BleakScanner, BLEDevice, AdvertisementData

from app.config.settings import Settings 


async def scan_for_climate_station(
    settings: Settings,
    timeout_seconds: float | None = None,
    logger: Optional[logging.Logger] = None,
) -> Optional[BLEDevice]:
    """Scanned nach ClimateStation und gibt MAC zurück."""
    target_name = settings.ble_device_name
    logger = logger or logging.getLogger(__name__)
    
    logger.info(f"Scanning for '{target_name}' (Timeout: {timeout_seconds or settings.ble_scan_timeout_seconds}s)...")
    
    found_device = Optional[BLEDevice] = None
    stop_event = asyncio.Event()
    
    def detection_callback(device: BLEDevice, advertisement_data: AdvertisementData):
        nonlocal found_device
        if device.name == target_name:
            found_device = device
            logger.info(f"ClimateStation gefunden: {device.address} (RSSI: {advertisement_data.rssi})")
            stop_event.set() 
    
    scanner = BleakScanner(detection_callback)
    
    try:
        await scanner.start()
        await asyncio.wait_for(stop_event.wait(), timeout=timeout_seconds or settings.ble_scan_timeout_seconds)
        return found_device
    except asyncio.TimeoutError:
        logger.warning(f"No ClimateStation found within {timeout_seconds}s")
        return None
    finally:
        await scanner.stop()


async def main():
    """Test entry point."""
    import logging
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