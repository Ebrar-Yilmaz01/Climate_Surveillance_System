"""
Service for reporting alert state changes to the backend.

This module maps local alert objects to backend DTOs and forwards them
through the backend client.
"""

from __future__ import annotations

import logging

from app.adapters.http.backend_client import BackendClient
from app.adapters.http.mappers.alert_mapper import AlertMapper
from app.domain.models import ActiveAlert

logger = logging.getLogger(__name__)


class BackendAlertService:
    """
    Service for sending alert updates to the backend.
    """

    def __init__(self, backend_client: BackendClient) -> None:
        """
        Creates a new backend alert service instance.

        :param backend_client: HTTP client used for backend communication
        """
        self.backend_client = backend_client

    async def report_alert(self, alert: ActiveAlert) -> None:
        """
        Reports an alert state to the backend.

        The alert is first mapped to the backend transport format and is
        then sent using the configured backend client.

        :param alert: alert to report
        """
        alert_dto = AlertMapper.to_dto(alert)
        await self.backend_client.send_alert(alert_dto)

        logger.info(
            "Reported alert to backend for room=%s type=%s start=%s end=%s",
            alert.room_id,
            alert.warning_type.value,
            alert.start_time,
            alert.end_time,
        )