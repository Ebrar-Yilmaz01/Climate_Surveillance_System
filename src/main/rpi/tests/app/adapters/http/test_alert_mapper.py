from __future__ import annotations

from datetime import datetime

from app.adapters.http.dto.alert_dto import AlertReportDTO
from app.adapters.http.mappers.alert_mapper import AlertMapper
from app.domain.models import ActiveAlert, WarningType


def test_to_dto_maps_active_alert_to_alert_report_dto():
    start_time = datetime(2026, 5, 20, 12, 0, 0)
    end_time = datetime(2026, 5, 20, 12, 30, 0)

    alert = ActiveAlert(
        room_id="42",
        warning_type=WarningType.TEMPERATURE,
        message="Temperatur ist über dem Grenzwert.",
        threshold=26.0,
        actual_value=28.5,
        severity="medium",
        direction="high",
        start_time=start_time,
        end_time=end_time,
        tip_id=7,
        tip_text="Lüften empfohlen.",
    )

    dto = AlertMapper.to_dto(alert)

    assert isinstance(dto, AlertReportDTO)
    assert dto.room_id == 42
    assert dto.message == "Temperatur ist über dem Grenzwert."
    assert dto.measurement_type == "temperature"
    assert dto.threshold == 26.0
    assert dto.actual_value == 28.5
    assert dto.severity == "medium"
    assert dto.start_time == start_time
    assert dto.end_time == end_time
    assert dto.tip_id == 7
    assert dto.tip_text == "Lüften empfohlen."


def test_to_dto_keeps_optional_fields_none():
    start_time = datetime(2026, 5, 20, 12, 0, 0)

    alert = ActiveAlert(
        room_id="7",
        warning_type=WarningType.HUMIDITY,
        message="Luftfeuchtigkeit ist unter dem Grenzwert.",
        threshold=30.0,
        actual_value=25.0,
        severity="low",
        direction="low",
        start_time=start_time,
        end_time=None,
        tip_id=None,
        tip_text=None,
    )

    dto = AlertMapper.to_dto(alert)

    assert dto.room_id == 7
    assert dto.measurement_type == "humidity"
    assert dto.end_time is None
    assert dto.tip_id is None
    assert dto.tip_text is None