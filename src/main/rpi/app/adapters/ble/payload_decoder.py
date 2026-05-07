from __future__ import annotations

from datetime import datetime, timezone

from app.domain.models import Measurement


class PayloadDecodeError(ValueError):
    pass


def decode_measurement_payload(
    payload: bytes,
    sensor_id: str,
    room_id: str | None = None,
) -> Measurement:
    try:
        decoded = payload.decode("utf-8").strip()
    except UnicodeDecodeError as exc:
        raise PayloadDecodeError("Payload is not valid UTF-8") from exc

    if "|" not in decoded:
        raise PayloadDecodeError("Expected format 'StationID|temp,hum,air'")

    station_part, data_part = decoded.split("|", 1)

    parts = data_part.split(",")
    if len(parts) != 3:
        raise PayloadDecodeError(
            "Expected payload format 'temperature,humidity,air_quality'"
        )

    try:
        temperature = float(parts[0])
        humidity = float(parts[1])
        air_quality = float(parts[2])
    except ValueError as exc:
        raise PayloadDecodeError("Payload fields must be valid floats") from exc

    return Measurement(
        sensor_id=station_part,
        room_id=room_id,
        temperature=temperature,
        humidity=humidity,
        air_quality=air_quality,
        received_at=datetime.now(timezone.utc),
    )
