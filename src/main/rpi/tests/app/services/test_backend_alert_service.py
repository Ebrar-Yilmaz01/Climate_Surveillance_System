from __future__ import annotations

from datetime import datetime
from unittest.mock import AsyncMock, Mock, patch

import pytest

from app.adapters.http.dto.alert_dto import AlertReportDTO
from app.domain.models import ActiveAlert, WarningType
from app.services.alerts.backend_alert_service import BackendAlertService


def _alert() -> ActiveAlert:
    return ActiveAlert(
        room_id="12",
        warning_type=WarningType.AIR_QUALITY,
        message="Air quality ist unter dem Grenzwert.",
        threshold=150.0,
        actual_value=120.0,
        severity="high",
        direction="low",
        start_time=datetime(2026, 5, 20, 12, 0, 0),
        end_time=None,
        tip_id=3,
        tip_text="Stoßlüften empfohlen.",
    )


@pytest.mark.asyncio
async def test_report_alert_maps_alert_and_sends_it_to_backend_client():
    alert = _alert()
    backend_client = Mock()
    backend_client.send_alert = AsyncMock()
    service = BackendAlertService(backend_client)

    dto = AlertReportDTO(
        room_id=12,
        message=alert.message,
        measurement_type=alert.warning_type.value,
        threshold=alert.threshold,
        actual_value=alert.actual_value,
        severity=alert.severity,
        start_time=alert.start_time,
        end_time=alert.end_time,
        tip_id=alert.tip_id,
        tip_text=alert.tip_text,
    )

    with patch(
        "app.services.alerts.backend_alert_service.AlertMapper.to_dto",
        return_value=dto,
    ) as to_dto_mock:
        await service.report_alert(alert)

    to_dto_mock.assert_called_once_with(alert)
    backend_client.send_alert.assert_awaited_once_with(dto)


@pytest.mark.asyncio
async def test_report_alert_propagates_client_exception():
    alert = _alert()
    backend_client = Mock()
    backend_client.send_alert.side_effect = RuntimeError("backend failed")
    service = BackendAlertService(backend_client)

    dto = AlertReportDTO(
        room_id=12,
        message=alert.message,
        measurement_type=alert.warning_type.value,
        threshold=alert.threshold,
        actual_value=alert.actual_value,
        severity=alert.severity,
        start_time=alert.start_time,
        end_time=alert.end_time,
        tip_id=alert.tip_id,
        tip_text=alert.tip_text,
    )

    with patch(
        "app.services.alerts.backend_alert_service.AlertMapper.to_dto",
        return_value=dto,
    ):
        with pytest.raises(RuntimeError, match="backend failed"):
            await service.report_alert(alert)