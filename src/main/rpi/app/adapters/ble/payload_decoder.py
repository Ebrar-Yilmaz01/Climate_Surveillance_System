from __future__ import annotations

import json
from datetime import datetime, timezone

from app.domain.models import Measurement


class PayloadDecodeError(ValueError):
    pass


def decode_measurement_payload(payload: bytes, room_id: str | None = None) -> Measurement:
    try:
        raw = json.loads(payload.decode("utf-8"))
    except (UnicodeDecodeError, json.JSONDecodeError) as exc:
        raise PayloadDecodeError("Payload is not valid UTF-8 JSON") from exc

    required_fields = ["sensor_id", "temperature", "humidity", "air_quality"]
    missing_fields = [field for field in required_fields if field not in raw]
    if missing_fields:
        raise PayloadDecodeError(f"Missing required fields: {', '.join(missing_fields)}")

    try:
        measurement = Measurement(
            sensor_id=str(raw["sensor_id"]),
            room_id=room_id,
            temperature=float(raw["temperature"]),
            humidity=float(raw["humidity"]),
            air_quality=float(raw["air_quality"]),
            received_at=datetime.now(timezone.utc),
            sequence_number=int(raw["seq"]) if "seq" in raw and raw["seq"] is not None else None,
        )
    except (TypeError, ValueError) as exc:
        raise PayloadDecodeError("Payload fields have invalid types") from exc

    return measurement