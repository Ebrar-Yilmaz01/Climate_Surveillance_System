# src/main_service.py
import asyncio
from src.rest_client import WebappClient
from src.dtos import SensorMeasurement
from src.ble_client import scan_for_arduino, ArduinoSensorStation

async def main():
    WEBAPP_URL = "http://localhost:8080"  # Eure Webapp
    PI_ID = "demo_pi_001"

    async with WebappClient(WEBAPP_URL, PI_ID) as rest_client:
        print("🚀 DURCHSTICH BLE+REST!")

        # 1. Arduino finden
        arduino_addr = await scan_for_arduino()
        if not arduino_addr:
            print("❌ Kein Arduino gefunden!")
            return

        async with ArduinoSensorStation(arduino_addr) as ble_station:
            # 2. 3x Messungen
            for i in range(3):
                print(f"\n🔄 Runde {i+1}/3")

                # 3. BLE → Sensoren lesen
                meas = await ble_station.read_sensors()
                if meas:
                    print(f"   🌡️  Temp: {meas.temperature}°C")

                    # 4. REST → Webapp
                    success = await rest_client.upload_measurements([meas])
                    print(f"   📡 Webapp: {'✅' if success else '❌'}")
                else:
                    print("   ❌ BLE Sensor read failed")

                await rest_client.heartbeat(1)
                await asyncio.sleep(2)

        print("🎉 DURCHSTICH: Arduino→RPi→Webapp!")

if __name__ == "__main__":
    asyncio.run(main())
