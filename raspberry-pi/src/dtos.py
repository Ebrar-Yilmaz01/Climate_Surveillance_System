from pydantic import BaseModel
from datetime import datetime
from typing import List
from enum import Enum

class DeviceStatus(str, Enum):
    ONLINE = "ONLINE"
    OFFLINE = "OFFLINE"

class SensorMeasurement(BaseModel):
    station_id: str
    timestamp: str
    temperature: float
    humidity: float
    air_quality: int

class SensorDataBatch(BaseModel):
    raspberry_id: str
    measurements: List[SensorMeasurement]

class AlertReport(BaseModel):
    raspberry_id: str
    station_id: str
    alert_type: str      # "TEMP_HIGH"
    since: datetime
    severity: str        # "LOW|HIGH"

class HeartbeatDTO(BaseModel):
    raspberry_id: str
    timestamp: str
    status: DeviceStatus
    connected_sensors: int


class ThresholdConfig(BaseModel):
    room_id: str
    temperature_max: float
    humidity_max: float
    air_quality_max: int

class SensorStationAssignment(BaseModel):
    station_id: str
    room_id: str

class RoomOccupancy(BaseModel):
    room_id: str
    current_occupancy: int
    privacy_active: bool  # <5 Personen?
