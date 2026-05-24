from __future__ import annotations

import logging
from datetime import datetime, timezone
from typing import Any

import requests

from app.adapters.http.dto.alert_dto import AlertReportDTO
from app.adapters.http.dto.config_dto import RaspberryConfigDTO
from app.adapters.http.dto.occupancy_dto import RoomOccupancyDTO
from app.adapters.http.dto.registration_dto import (RaspberryRegistrationDTO,RegistrationResponseDTO,)
from main.rpi.app.adapters.http.dto.measurement_dto import SensorDataBatchDTO, SensorMeasurementDTO
from app.adapters.http.dto.sensor_station_assignment_dto import (SensorStationAssignmentDTO,)
from app.adapters.http.dto.threshold_dto import ThresholdConfigDTO

logger = logging.getLogger(__name__)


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
        url = f"{self.base_url}{path}"
        logger.info(
            "HTTP GET start url=%s device_id=%s params=%s timeout=%s",
            url,
            self.device_id,
            params,
            self.timeout_seconds,
        )

        try:
            response = self.session.get(
                url,
                params=params,
                timeout=self.timeout_seconds,
            )
            logger.info(
                "HTTP GET response url=%s status=%s",
                url,
                response.status_code,
            )
            response.raise_for_status()
            return response
        except requests.RequestException:
            logger.exception(
                "HTTP GET failed url=%s device_id=%s params=%s",
                url,
                self.device_id,
                params,
            )
            raise

    def _post(self, path: str, payload: dict[str, Any]) -> requests.Response:
        url = f"{self.base_url}{path}"
        logger.info(
            "HTTP POST start url=%s device_id=%s timeout=%s",
            url,
            self.device_id,
            self.timeout_seconds,
        )

        try:
            response = self.session.post(
                url,
                json=payload,
                timeout=self.timeout_seconds,
            )
            logger.info(
                "HTTP POST response url=%s status=%s",
                url,
                response.status_code,
            )
            response.raise_for_status()
            return response
        except requests.RequestException:
            logger.exception(
                "HTTP POST failed url=%s device_id=%s",
                url,
                self.device_id,
            )
            raise

    async def register_raspberry(
        self,
        dto: RaspberryRegistrationDTO,
    ) -> RegistrationResponseDTO:
        logger.info("Registering raspberry device_id=%s", self.device_id)
        response = self._post("/api/raspberry/register", dto.to_dict())
        logger.info("Raspberry registration completed device_id=%s", self.device_id)
        return RegistrationResponseDTO.from_dict(response.json())

    async def upload_measurements(
        self,
        raspberry_id: int,
        measurements: list[SensorMeasurementDTO],
    ) -> list[int]:
        logger.info(
            "Uploading measurement batch raspberry_id=%s count=%s",
            raspberry_id,
            len(measurements),
        )

        batch_dto = SensorDataBatchDTO(
            raspberry_id=raspberry_id,
            measurements=measurements,
        )

        payload = batch_dto.to_dict()
        logger.info("Measurement upload payload=%s", payload)

        response = self._post("/api/raspberry/sensordata", payload)

        if not response.content:
            logger.warning(
                "Measurement upload returned empty response raspberry_id=%s",
                raspberry_id,
            )
            return []

        body = response.json()
        if not isinstance(body, dict):
            raise ValueError("Measurement upload response must be a JSON object.")

        uploaded_local_ids = body.get("uploaded_ids", [])
        if not isinstance(uploaded_local_ids, list):
            raise ValueError("Measurement upload response field 'uploaded_ids' must be a list.")

        logger.info(
            "Measurement upload completed raspberry_id=%s uploaded_local_ids_count=%s",
            raspberry_id,
            len(uploaded_local_ids),
        )
        return [int(item) for item in uploaded_local_ids]

    async def fetch_config(self, raspberry_id: str) -> RaspberryConfigDTO:
        logger.info("Fetching config raspberry_id=%s", raspberry_id)
        response = self._get(
            "/raspberry/api/config",
            params={"raspberryId": raspberry_id},
        )
        logger.info("Fetched config raspberry_id=%s", raspberry_id)
        return RaspberryConfigDTO.from_dict(response.json())

    async def fetch_thresholds(self, raspberry_id: str) -> list[ThresholdConfigDTO]:
        logger.info("Fetching thresholds raspberry_id=%s", raspberry_id)
        response = self._get(
            "/raspberry/api/thresholds",
            params={"raspberryId": raspberry_id},
        )
        data = response.json()
        logger.info(
            "Fetched thresholds raspberry_id=%s count=%s",
            raspberry_id,
            len(data),
        )
        return [ThresholdConfigDTO.from_dict(item) for item in data]

    async def fetch_occupancies(self, raspberry_id: str) -> list[RoomOccupancyDTO]:
        logger.info("Fetching occupancies raspberry_id=%s", raspberry_id)
        response = self._get(
            "/raspberry/api/occupancy",
            params={"raspberryId": raspberry_id},
        )
        data = response.json()
        logger.info(
            "Fetched occupancies raspberry_id=%s count=%s",
            raspberry_id,
            len(data),
        )
        return [RoomOccupancyDTO.from_dict(item) for item in data]

    async def fetch_sensor_station_assignments(
        self,
        raspberry_id: str,
    ) -> list[SensorStationAssignmentDTO]:
        logger.info("Fetching sensor station assignments raspberry_id=%s", raspberry_id)
        response = self._get(
            "/raspberry/api/sensor-stations",
            params={"raspberryId": raspberry_id},
        )
        data = response.json()
        logger.info(
            "Fetched sensor station assignments raspberry_id=%s count=%s",
            raspberry_id,
            len(data),
        )
        return [SensorStationAssignmentDTO.from_dict(item) for item in data]

    async def send_alert(self, alert_dto: AlertReportDTO) -> None:
        logger.info("Sending alert to backend device_id=%s", self.device_id)
        self._post("/api/raspberry/alerts", alert_dto.to_dict())
        logger.info("Sent alert to backend device_id=%s", self.device_id)

    async def send_heartbeat(
        self,
        raspberry_id: int,
        status: str = "ONLINE",
        connected_sensors: int | None = None,
    ) -> RaspberryConfigDTO | None:
        logger.info(
            "Sending heartbeat raspberry_id=%s status=%s connected_sensors=%s",
            raspberry_id,
            status,
            connected_sensors,
        )

        payload = {
            "raspberryId": int(raspberry_id),
            "timestamp": datetime.now().isoformat(),
            "status": status,
        }

        if connected_sensors is not None:
            payload["connectedSensors"] = int(connected_sensors)

        response = self._post("/api/raspberry/heartbeat", payload)

        logger.info(
            "Sent heartbeat raspberry_id=%s status=%s connected_sensors=%s",
            raspberry_id,
            status,
            connected_sensors,
        )

        if not response.content:
            return None

        body = response.json()
        logger.info(
        "Heartbeat payload summary roomId=%s thresholds=%s occupancy=%s sensorStations=%s",
        body.get("roomId") if isinstance(body, dict) else None,
        body.get("thresholds") if isinstance(body, dict) else None,
        body.get("occupancy") if isinstance(body, dict) else None,
        body.get("sensorStations") if isinstance(body, dict) else None,)
        if not body:
            return None

        logger.info("Heartbeat returned config payload for raspberry_id=%s", raspberry_id)
        return RaspberryConfigDTO.from_dict(body)