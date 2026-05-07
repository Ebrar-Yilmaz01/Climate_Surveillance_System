from __future__ import annotations

from datetime import datetime, timezone

import requests

from app.adapters.http.dto.alert_dto import AlertReportDTO
from app.adapters.http.dto.config_dto import RaspberryConfigDTO
from app.adapters.http.dto.heartbeat_dto import HeartbeatDTO
from app.adapters.http.dto.registration_dto import (
    RaspberryRegistrationDTO,
    RegistrationResponseDTO,
)
from app.adapters.http.dto.sensor_data_dto import SensorDataBatchDTO


class BackendClient:
    def __init__(self, base_url: str, device_id: str):
        self.base_url = base_url.rstrip("/")
        self.device_id = device_id
        self.session = requests.Session()

    def register_raspberry(
        self,
        dto: RaspberryRegistrationDTO,
    ) -> RegistrationResponseDTO:
        response = self.session.post(
            f"{self.base_url}/api/raspberry/register",
            json=dto.to_dict(),
        )
        response.raise_for_status()
        return RegistrationResponseDTO.from_dict(response.json())

    def send_sensor_data(self, batch_dto: SensorDataBatchDTO) -> None:
        response = self.session.post(
            f"{self.base_url}/api/raspberry/sensordata",
            json=batch_dto.to_dict(),
        )
        response.raise_for_status()

    def get_config(self) -> RaspberryConfigDTO:
        response = self.session.get(f"{self.base_url}/raspberry/api/config")
        response.raise_for_status()
        return RaspberryConfigDTO.from_dict(response.json())

    def send_alert(self, alert_dto: AlertReportDTO) -> None:
        response = self.session.post(
            f"{self.base_url}/api/raspberry/alerts",
            json=alert_dto.to_dict(),
        )
        response.raise_for_status()

    def send_heartbeat(self, raspberry_id: int, status: str = "ONLINE") -> None:
        heartbeat_dto = HeartbeatDTO(
            raspberry_id=raspberry_id,
            timestamp=datetime.now(timezone.utc),
            status=status,
        )
        response = self.session.post(
            f"{self.base_url}/api/raspberry/heartbeat",
            json=heartbeat_dto.to_dict(),
        )
        response.raise_for_status()