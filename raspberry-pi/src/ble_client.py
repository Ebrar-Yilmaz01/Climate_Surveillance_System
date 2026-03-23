import asyncio
import logging
from bleak import BleakClient, BleakScanner
from bleak.backends.scanner import AdvertisementData
from typing import Optional, List
from .dtos import SensorMeasurement

# Service/Characteristic UUIDs aus Arduino-Code (Kollege hat diese!)
SENSOR_SERVICE_UUID = "12345678-1234-1234-1234-123456789abc"  # ← ANPASSEN!
TEMP_CHAR_UUID = "87654321-4321-4321-4321-cba987654321"     # ← ANPASSEN!

class ArduinoSensorStation:
    def __init__(self, device_address: str):
        self.address = device_address
        self.client: Optional[BleakClient] = None

    async def connect(self) -> bool:
        """Verbinde mit Arduino BLE Peripheral"""
        try:
            self.client = BleakClient(self.address, timeout=10.0)
            await self.client.connect()
            logging.info(f"✅ BLE Connected: {self.address}")
            return True
        except Exception as e:
            logging.error(f"❌ BLE Connect failed: {e}")
            return False

    async def read_sensors(self) -> Optional[SensorMeasurement]:
        """Lese Temperatur, Luftfeuchtigkeit, Luftqualität"""
        if not self.client or not self.client.is_connected:
            return None

        try:
            # Temperature Characteristic lesen
            temp_bytes = await self.client.read_gatt_char(TEMP_CHAR_UUID)
            temp = float(temp_bytes.decode().strip())  # Arduino sendet als String

            # Weitere Characteristics...
            # humidity_bytes = await self.client.read_gatt_char(HUMIDITY_UUID)
            # air_bytes = await self.client.read_gatt_char(AIR_QUALITY_UUID)

            meas = SensorMeasurement(
                station_id=self.address[-8:],  # Letzte 8 Zeichen MAC
                timestamp="2026-03-23T10:00:00",
                temperature=temp,
                humidity=45.0,  # Mock bis Characteristics da
                air_quality=800
            )
            return meas
        except Exception as e:
            logging.error(f"❌ Sensor read failed: {e}")
            return None

    async def disconnect(self):
        if self.client and self.client.is_connected:
            await self.client.disconnect()
            logging.info("🔌 BLE Disconnected")

SCAN_MOCK_MODE = False  # Mock deaktiviert für realen Durchstich

async def scan_for_arduino(timeout: float = 5.0) -> Optional[str]:
    """Scan nach Arduino BLE Device - FIX: devices als nonlocal"""
    devices: List[str] = []

    def detection_callback(device, advertisement_data: AdvertisementData):
        """Callback für BleakScanner - FIX: nonlocal devices"""
        name = device.name or str(device.address)  # name kann None sein
        if "SensorStation" in name:  # ← Arduino-Name anpassen!
            logging.info(f"🎯 Arduino gefunden: {device.address}")
            devices.append(device.address)

    try:
        scanner = BleakScanner(detection_callback=detection_callback)
        await scanner.start()
        await asyncio.sleep(timeout)
        await scanner.stop()
    except Exception as e:
        logging.error(f"❌ Scanner Fehler: {e}")

    return devices[0] if devices else None
