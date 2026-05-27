"""
HTTP client for Raspberry Pi backend communication.

This module wraps the backend API used by the Raspberry Pi runtime for
registration, configuration sync, measurement upload, alert reporting,
and heartbeat communication.
"""

from __future__ import annotations

import logging
from datetime import datetime
from http.client import RemoteDisconnected
from typing import Any

import requests
from requests import Response
from requests.exceptions import (
    ConnectionError,
    ConnectTimeout,
    HTTPError,
    ReadTimeout,
    Timeout,
)

from app.adapters.http.dto.alert_dto import AlertReportDTO
from app.adapters.http.dto.config_dto import RaspberryConfigDTO
from app.adapters.http.dto.measurement_dto import SensorDataBatchDTO, SensorMeasurementDTO
from app.adapters.http.dto.occupancy_dto import RoomOccupancyDTO
from app.adapters.http.dto.registration_dto import (
    RaspberryRegistrationDTO,
    RegistrationResponseDTO,
)
from app.adapters.http.dto.sensor_station_assignment_dto import SensorStationAssignmentDTO
from app.adapters.http.dto.threshold_dto import ThresholdConfigDTO

logger = logging.getLogger(__name__)


class BackendUnavailableError(Exception):
    """
    Raised when the backend cannot be reached over the network.
    """

    pass


class BackendClient:
    """
    Client for HTTP communication with the ClimateCanary backend.
    """

    def __init__(
        self,
        base_url: str,
        device_id: str,
        timeout_seconds: float = 10.0,
    ) -> None:
        """
        Creates a backend client with a persistent HTTP session.

        :param base_url: backend base URL
        :param device_id: logical Raspberry Pi device identifier
        :param timeout_seconds: read timeout in seconds
        """
        self.base_url = base_url.rstrip("/")
        self.device_id = device_id
        self.timeout_seconds = timeout_seconds
        self.connect_timeout_seconds = 2.0
        self.read_timeout_seconds = timeout_seconds
        self.session = requests.Session()

    def _request_timeout(self) -> tuple[float, float]:
        return (self.connect_timeout_seconds, self.read_timeout_seconds)

    def _is_remote_disconnect(self, exc: ConnectionError) -> bool:
        current: BaseException | None = exc
        while current is not None:
            if isinstance(current, RemoteDisconnected):
                return True
            current = current.__cause__ or current.__context__
        return "Remote end closed connection without response" in str(exc)

    def _response_preview(self, response: Response | None, max_len: int = 300) -> str | None:
        if response is None:
            return None
        try:
            text = response.text
        except Exception:
            return None
        if not text:
            return None
        text = " ".join(text.split())
        return text[:max_len]

    def _backend_unreachable_message(self, url: str) -> str:
        return (
            f"Backend unter {self.base_url} ist aktuell nicht erreichbar. "
            f"Anfrage an {url} konnte nicht aufgebaut werden."
        )

    def _get(
        self,
        path: str,
        params: dict[str, Any] | None = None,
    ) -> Response:
        """
        Executes a GET request against the backend.

        :param path: backend path relative to the base URL
        :param params: optional query parameters
        :return: successful HTTP response
        :raises BackendUnavailableError: if the backend is unreachable
        :raises requests.RequestException: if another request error occurs
        """
        url = f"{self.base_url}{path}"
        timeout = self._request_timeout()

        logger.info(
            "HTTP GET start url=%s device_id=%s params=%s timeout=%s",
            url,
            self.device_id,
            params,
            timeout,
        )

        try:
            response = self.session.get(
                url,
                params=params,
                timeout=timeout,
            )
            logger.info(
                "HTTP GET response url=%s status=%s",
                url,
                response.status_code,
            )
            response.raise_for_status()
            return response
        except ConnectTimeout as exc:
            message = self._backend_unreachable_message(url)
            logger.warning(
                "%s device_id=%s params=%s reason=connect-timeout",
                message,
                self.device_id,
                params,
            )
            raise BackendUnavailableError(message) from exc
        except ReadTimeout as exc:
            message = (
                f"Backend unter {self.base_url} antwortet zu langsam. "
                f"GET {url} hat das Timeout überschritten."
            )
            logger.warning(
                "%s device_id=%s params=%s reason=read-timeout",
                message,
                self.device_id,
                params,
            )
            raise BackendUnavailableError(message) from exc
        except HTTPError as exc:
            logger.error(
                "HTTP GET returned error status url=%s device_id=%s params=%s status=%s response_preview=%s",
                url,
                self.device_id,
                params,
                exc.response.status_code if exc.response is not None else None,
                self._response_preview(exc.response),
            )
            raise
        except ConnectionError as exc:
            if self._is_remote_disconnect(exc):
                message = (
                    f"Backend unter {self.base_url} hat die Verbindung vorzeitig geschlossen. "
                    f"GET {url} konnte nicht abgeschlossen werden."
                )
                logger.warning(
                    "%s device_id=%s params=%s reason=remote-disconnect",
                    message,
                    self.device_id,
                    params,
                )
            else:
                message = self._backend_unreachable_message(url)
                logger.warning(
                    "%s device_id=%s params=%s error=%s",
                    message,
                    self.device_id,
                    params,
                    exc,
                )
            raise BackendUnavailableError(message) from exc
        except Timeout as exc:
            message = (
                f"Backend unter {self.base_url} hat nicht rechtzeitig geantwortet. "
                f"GET {url} lief ins Timeout."
            )
            logger.warning(
                "%s device_id=%s params=%s reason=timeout",
                message,
                self.device_id,
                params,
            )
            raise BackendUnavailableError(message) from exc

    def _post(self, path: str, payload: dict[str, Any]) -> Response:
        """
        Executes a POST request against the backend.

        :param path: backend path relative to the base URL
        :param payload: JSON request payload
        :return: successful HTTP response
        :raises BackendUnavailableError: if the backend is unreachable
        :raises requests.RequestException: if another request error occurs
        """
        url = f"{self.base_url}{path}"
        timeout = self._request_timeout()

        logger.info(
            "HTTP POST start url=%s device_id=%s timeout=%s",
            url,
            self.device_id,
            timeout,
        )

        try:
            response = self.session.post(
                url,
                json=payload,
                timeout=timeout,
            )
            logger.info(
                "HTTP POST response url=%s status=%s",
                url,
                response.status_code,
            )
            response.raise_for_status()
            return response
        except ConnectTimeout as exc:
            message = self._backend_unreachable_message(url)
            logger.warning(
                "%s device_id=%s payload=%s reason=connect-timeout",
                message,
                self.device_id,
                payload,
            )
            raise BackendUnavailableError(message) from exc
        except ReadTimeout as exc:
            message = (
                f"Backend unter {self.base_url} antwortet zu langsam. "
                f"POST {url} hat das Timeout überschritten."
            )
            logger.warning(
                "%s device_id=%s payload=%s reason=read-timeout",
                message,
                self.device_id,
                payload,
            )
            raise BackendUnavailableError(message) from exc
        except HTTPError as exc:
            logger.error(
                "HTTP POST returned error status url=%s device_id=%s status=%s payload=%s response_preview=%s",
                url,
                self.device_id,
                exc.response.status_code if exc.response is not None else None,
                payload,
                self._response_preview(exc.response),
            )
            raise
        except ConnectionError as exc:
            if self._is_remote_disconnect(exc):
                message = (
                    f"Backend unter {self.base_url} hat die Verbindung vorzeitig geschlossen. "
                    f"POST {url} konnte nicht abgeschlossen werden."
                )
                logger.warning(
                    "%s device_id=%s payload=%s reason=remote-disconnect",
                    message,
                    self.device_id,
                    payload,
                )
            else:
                message = self._backend_unreachable_message(url)
                logger.warning(
                    "%s device_id=%s payload=%s error=%s",
                    message,
                    self.device_id,
                    payload,
                    exc,
                )
            raise BackendUnavailableError(message) from exc
        except Timeout as exc:
            message = (
                f"Backend unter {self.base_url} hat nicht rechtzeitig geantwortet. "
                f"POST {url} lief ins Timeout."
            )
            logger.warning(
                "%s device_id=%s payload=%s reason=timeout",
                message,
                self.device_id,
                payload,
            )
            raise BackendUnavailableError(message) from exc

    async def register_raspberry(
        self,
        dto: RaspberryRegistrationDTO,
    ) -> RegistrationResponseDTO:
        """
        Registers the Raspberry Pi device at the backend.

        :param dto: registration request DTO
        :return: registration response DTO
        """
        logger.info("Registering raspberry device_id=%s", self.device_id)
        response = self._post("/api/raspberry/register", dto.to_dict())
        logger.info("Raspberry registration completed device_id=%s", self.device_id)
        return RegistrationResponseDTO.from_dict(response.json())

    async def upload_measurements(
        self,
        raspberry_id: int,
        measurements: list[SensorMeasurementDTO],
    ) -> list[int]:
        """
        Uploads a batch of sensor measurements to the backend.

        The backend may return the list of uploaded local measurement ids.

        :param raspberry_id: numeric Raspberry Pi identifier
        :param measurements: measurements to upload
        :return: list of uploaded local measurement ids
        """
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
        """
        Fetches the full Raspberry Pi configuration from the backend.

        :param raspberry_id: Raspberry Pi identifier
        :return: configuration DTO
        """
        logger.info("Fetching config raspberry_id=%s", raspberry_id)
        response = self._get(
            "/raspberry/api/config",
            params={"raspberryId": raspberry_id},
        )
        logger.info("Fetched config raspberry_id=%s", raspberry_id)
        return RaspberryConfigDTO.from_dict(response.json())

    async def fetch_thresholds(self, raspberry_id: str) -> list[ThresholdConfigDTO]:
        """
        Fetches threshold configurations for the Raspberry Pi.

        :param raspberry_id: Raspberry Pi identifier
        :return: list of threshold DTOs
        """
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
        """
        Fetches occupancy information for the Raspberry Pi.

        :param raspberry_id: Raspberry Pi identifier
        :return: list of occupancy DTOs
        """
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
        """
        Fetches sensor station assignments for the Raspberry Pi.

        :param raspberry_id: Raspberry Pi identifier
        :return: list of assignment DTOs
        """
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
        """
        Sends a threshold alert report to the backend.

        :param alert_dto: alert report DTO
        """
        logger.info("Sending alert to backend device_id=%s", self.device_id)
        self._post("/api/raspberry/alerts", alert_dto.to_dict())
        logger.info("Sent alert to backend device_id=%s", self.device_id)

    async def send_heartbeat(
        self,
        raspberry_id: int,
        status: str = "ONLINE",
        connected_sensors: int | None = None,
    ) -> RaspberryConfigDTO | None:
        """
        Sends a heartbeat to the backend and optionally receives updated config.

        :param raspberry_id: numeric Raspberry Pi identifier
        :param status: device status value
        :param connected_sensors: optional number of connected sensor stations
        :return: configuration DTO if returned by the backend, otherwise none
        """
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
            body.get("sensorStations") if isinstance(body, dict) else None,
        )
        if not body:
            return None

        logger.info("Heartbeat returned config payload for raspberry_id=%s", raspberry_id)
        return RaspberryConfigDTO.from_dict(body)