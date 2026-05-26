"""
Payload decoding helpers for BLE measurement data.

This module converts raw BLE payload bytes into typed Measurement
objects and raises a dedicated error if the payload format is invalid.
"""

from __future__ import annotations

from datetime import datetime, timezone

from app.domain.models import Measurement


class PayloadDecodeError(ValueError):
    """
    Raised when a BLE measurement payload cannot be decoded.
    """
    pass


def decode_measurement_payload(
    payload: bytes,
    sensor_id: str,
    room_id: str | None = None,
) -> Measurement:
    """
    Decodes a raw BLE measurement payload into a Measurement object.

    Expected payload format:
    'StationID|temperature,humidity,air_quality'

    :param payload: raw BLE payload bytes
    :param sensor_id: expected sensor station identifier
    :param room_id: optional room assignment to attach to the measurement
    :return: decoded Measurement object
    :raises PayloadDecodeError: if the payload is malformed or not UTF-8
    """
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