import pytest
import asyncio
from src.rest_client import WebappClient
from src.dtos import SensorMeasurement
from datetime import datetime

@pytest.mark.asyncio
async def test_client_upload():
    """Teste mit MOCK-Server später, jetzt Syntax"""
    client = WebappClient("http://127.0.0.1:8000", "test_pi")

    meas = SensorMeasurement(
        station_id="station_xyz",
        timestamp="2026-03-22T21:15:12",
        temperature=23.5,
        humidity=45.2,
        air_quality=800
    )

    success = await client.upload_measurements([meas])
    assert success  # Wird failen ohne Mock → gut für später
    await client.close()
