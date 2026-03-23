import httpx
import asyncio
from typing import Optional, List
from datetime import datetime
from .dtos import *

meas = SensorMeasurement(
    station_id="station_xyz",
    timestamp=datetime.now().isoformat(),  # ← STRING statt datetime!
    temperature=23.5,
    humidity=45.2,
    air_quality=800
)

class WebappClient:
    def __init__(self, base_url: str, raspberry_id: str):
        self.base_url = base_url.rstrip('/')
        self.raspberry_id = raspberry_id
        self._client = httpx.AsyncClient(timeout=httpx.Timeout(10.0))

    async def register(self) -> dict:
        """Erstes Mal: Pi registrieren"""
        resp = await self._client.post(
            f"{self.base_url}/api/raspberry/register",
            json={"raspberry_id": self.raspberry_id, "room_name": "Room101"}  # Aus Config
        )
        resp.raise_for_status()
        return resp.json()

    async def heartbeat(self, connected_sensors: int = 0) -> bool:
        dto = HeartbeatDTO(
            raspberry_id=self.raspberry_id,
            timestamp=datetime.now(),
            status=DeviceStatus.ONLINE,
            connected_sensors=connected_sensors
        )
        resp = await self._client.post(f"{self.base_url}/api/raspberry/heartbeat", json=dto.model_dump())
        return resp.status_code == 200

    async def upload_measurements(self, measurements: List[SensorMeasurement]) -> bool:
        """Kern: Messwerte hochladen"""
        dto = SensorDataBatch(raspberry_id=self.raspberry_id, measurements=measurements)
        resp = await self._client.post(
            f"{self.base_url}/api/raspberry/sensor-data",
            json=dto.model_dump()
        )
        return resp.status_code in (200, 202)  # OK/ACCEPTED [file:2]

    async def report_alert(self, alert: AlertReport) -> bool:
        resp = await self._client.post(
            f"{self.base_url}/api/raspberry/alerts",
            json=alert.model_dump()
        )
        return resp.status_code == 200

    async def get_thresholds(self) -> Optional[ThresholdConfig]:
        resp = await self._client.get(f"{self.base_url}/raspberry-api/thresholds")
        if resp.status_code == 200:
            return ThresholdConfig(**resp.json())
        return None

    async def get_assigned_stations(self) -> List[str]:
        resp = await self._client.get(f"{self.base_url}/raspberry-api/sensor-stations")
        if resp.status_code == 200:
            data = resp.json()
            return [s.get("station_id") for s in data.get("sensor_stations", [])]
        return []

    async def close(self):
        await self._client.aclose()
