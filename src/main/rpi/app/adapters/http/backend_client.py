from __future__ import annotations

from datetime import datetime, timezone
from typing import Any

import requests

from app.adapters.http.dto.alert_dto import AlertReportDTO
from app.adapters.http.dto.config_dto import RaspberryConfigDTO
from app.adapters.http.dto.heartbeat_dto import HeartbeatDTO
from app.adapters.http.dto.occupancy_dto import RoomOccupancyDTO
from app.adapters.http.dto.registration_dto import (
    RaspberryRegistrationDTO,
    RegistrationResponseDTO,
)
from app.adapters.http.dto.sensor_data_dto import SensorDataBatchDTO, SensorDataDTO
from app.adapters.http.dto.sensor_station_assignment_dto import (
    SensorStationAssignmentDTO,
)
from app.adapters.http.dto.threshold_dto import ThresholdConfigDTO


class BackendClient:
    def __init__(
        self,
        base_url: str,
        device_id: str,
        timeout_seconds: float = 10.0,
    ) -> None:
        self.base_url = base_url.rstrip("/")
        self.device_id = device_id
        self.timeout_seconds = timeout_seconds
        self.session = requests.Session()

    def _get(
        self,
        path: str,
        params: dict[str, Any] | None = None,
    ) -> requests.Response:
        response = self.session.get(
            f"{self.base_url}{path}",
            params=params,
            timeout=self.timeout_seconds,
        )
        response.raise_for_status()
        return response

    def _post(self, path: str, payload: dict[str, Any]) -> requests.Response:
        response = self.session.post(
            f"{self.base_url}{path}",
            json=payload,
            timeout=self.timeout_seconds,
        )
        response.raise_for_status()
        return response

    async def register_raspberry(
        self,
        dto: RaspberryRegistrationDTO,
    ) -> RegistrationResponseDTO:
        response = self._post("/api/raspberry/register", dto.to_dict())
        return RegistrationResponseDTO.from_dict(response.json())

    async def upload_measurements(
        self,
        raspberry_id: str,
        measurements: list[SensorDataDTO],
    ) -> list[int]:
        batch_dto = SensorDataBatchDTO(
            raspberry_id=raspberry_id,
            measurements=measurements,
        )
        response = self._post("/api/raspberry/sensordata", batch_dto.to_dict())

        if not response.content:
            return []

        body = response.json()
        uploaded_ids = body.get("uploaded_ids", [])
        return [int(item) for item in uploaded_ids]

    async def fetch_config(self, raspberry_id: str) -> RaspberryConfigDTO:
        response = self._get(
            "/raspberry/api/config",
            params={"raspberryId": raspberry_id},
        )
        return RaspberryConfigDTO.from_dict(response.json())

    async def fetch_thresholds(self, raspberry_id: str) -> list[ThresholdConfigDTO]:
        response = self._get(
            "/raspberry/api/thresholds",
            params={"raspberryId": raspberry_id},
        )
        data = response.json()
        return [ThresholdConfigDTO.from_dict(item) for item in data]

    async def fetch_occupancies(self, raspberry_id: str) -> list[RoomOccupancyDTO]:
        response = self._get(
            "/raspberry/api/occupancy",
            params={"raspberryId": raspberry_id},
        )
        data = response.json()
        return [RoomOccupancyDTO.from_dict(item) for item in data]

    async def fetch_sensor_station_assignments(
        self,
        raspberry_id: str,
    ) -> list[SensorStationAssignmentDTO]:
        response = self._get(
            "/raspberry/api/sensor-stations",
            params={"raspberryId": raspberry_id},
        )
        data = response.json()
        return [SensorStationAssignmentDTO.from_dict(item) for item in data]

    async def send_alert(self, alert_dto: AlertReportDTO) -> None:
        self._post("/api/raspberry/alerts", alert_dto.to_dict())

    async def send_heartbeat(
        self,
        raspberry_id: int,
        status: str = "ONLINE",
    ) -> None:
        heartbeat_dto = HeartbeatDTO(
            raspberry_id=raspberry_id,
            timestamp=datetime.now(timezone.utc),
            status=status,
        )
        self._post("/api/raspberry/heartbeat", heartbeat_dto.to_dict())