from __future__ import annotations

import os
from dataclasses import dataclass
from pathlib import Path
from typing import Any

try:
    import yaml
except ImportError:
    yaml = None

from .constants import (
    DEFAULT_CONFIG_PATH,
    # Server
    DEFAULT_SERVER_BASE_URL,
    DEFAULT_SERVER_UPLOAD_INTERVAL_SECONDS,

    # Raspberry Pi
    DEFAULT_RASPBERRY_PI_ID,
    DEFAULT_ROOM_ID,

    # Storage
    DEFAULT_DATABASE_PATH,
    DEFAULT_LOG_LEVEL,
    DEFAULT_LOG_FILE_PATH,

    # BLE
    DEFAULT_BLE_DEVICE_NAME,
    DEFAULT_BLE_SERVICE_UUID,
    DEFAULT_BLE_DATA_CHARACTERISTIC_UUID,
    DEFAULT_BLE_COMMAND_CHARACTERISTIC_UUID,
    DEFAULT_BLE_SCAN_TIMEOUT_SECONDS,
    DEFAULT_BLE_CONNECT_TIMEOUT_SECONDS,
    DEFAULT_BLE_SCAN_RETRY_DELAY_SECONDS,
    DEFAULT_BLE_NOTIFICATION_ENABLED,

    # Payload
    DEFAULT_PAYLOAD_ENCODING,
    DEFAULT_PAYLOAD_DELIMITER,
    DEFAULT_PAYLOAD_DECIMALS,

    # Aggregation
    DEFAULT_AGGREGATION_MEASUREMENT_INTERVAL_SECONDS,
    DEFAULT_AGGREGATION_BUFFER_WINDOW_SECONDS,
    DEFAULT_AGGREGATION_MODE,

    # Commands
    DEFAULT_COMMAND_LED_RED,
    DEFAULT_COMMAND_LED_GREEN,
    DEFAULT_COMMAND_WARN_ON,
    DEFAULT_COMMAND_WARN_OFF,

    # Thresholds
    DEFAULT_TEMPERATURE_MAX,
    DEFAULT_HUMIDITY_MAX,
    DEFAULT_HUMIDITY_MIN,
    DEFAULT_AIR_QUALITY_MAX,

    # Misc
    DEFAULT_ALLOWED_SENSOR_IDS,
    DEFAULT_STATION_ID_PREFIX,
)


@dataclass(slots=True)
class Settings:
    # Server
    backend_base_url: str
    server_upload_interval_seconds: int

    # Raspberry Pi
    raspberry_pi_id: str
    room_id: str

    # Storage
    database_path: Path
    log_level: str
    log_file_path: Path

    # BLE
    ble_device_name: str
    ble_service_uuid: str
    ble_data_characteristic_uuid: str
    ble_command_characteristic_uuid: str
    ble_scan_timeout_seconds: float
    ble_connect_timeout_seconds: float
    ble_scan_retry_delay_seconds: float
    ble_notification_enabled: bool

    # Payload
    payload_encoding: str
    payload_delimiter: str
    payload_decimals: int

    # Aggregation
    aggregation_measurement_interval_seconds: int
    aggregation_buffer_window_seconds: int
    aggregation_mode: str

    # Commands
    command_led_red: str
    command_led_green: str
    command_warn_on: str
    command_warn_off: str

    # Thresholds
    thresholds_temperature_max: float
    thresholds_humidity_max: float
    thresholds_humidity_min: float
    thresholds_air_quality_max: float

    # Misc
    allowed_sensor_ids: tuple[str, ...]
    station_id_prefix: str


def load_settings(config_path: str | None = None) -> Settings:
    """Lädt Konfiguration aus conf.yaml, Env-Vars oder Defaults."""
    path = config_path or os.getenv("CONFIG_PATH") or str(DEFAULT_CONFIG_PATH)
    config = _load_yaml(path)

    return Settings(
        # Server
        backend_base_url=_get(config, os.getenv("WEBSERVER_BASE_URL"), ["server", "base_url"], DEFAULT_SERVER_BASE_URL),
        server_upload_interval_seconds=int(_get(config, os.getenv("SERVER_UPLOAD_INTERVAL_SECONDS"), ["server", "upload_interval_seconds"], DEFAULT_SERVER_UPLOAD_INTERVAL_SECONDS)),

        # Raspberry Pi
        raspberry_pi_id=_get(config, os.getenv("RASPBERRY_PI_ID"), ["raspberry_pi", "id"], DEFAULT_RASPBERRY_PI_ID),
        room_id=_get(config, os.getenv("ROOM_ID"), ["raspberry_pi", "room_id"], DEFAULT_ROOM_ID),

        # Storage
        database_path=Path(_get(config, os.getenv("DB_PATH"), ["database", "path"], DEFAULT_DATABASE_PATH)),
        log_level=_get(config, os.getenv("LOG_LEVEL"), ["logging", "level"], DEFAULT_LOG_LEVEL).upper(),
        log_file_path=Path(_get(config, os.getenv("LOG_FILE_PATH"), ["logging", "file_path"], DEFAULT_LOG_FILE_PATH)),

        # BLE
        ble_device_name=_get(config, os.getenv("BLE_DEVICE_NAME"), ["ble", "device_name"], DEFAULT_BLE_DEVICE_NAME),
        ble_service_uuid=_get(config, os.getenv("BLE_SERVICE_UUID"), ["ble", "service_uuid"], DEFAULT_BLE_SERVICE_UUID),
        ble_data_characteristic_uuid=_get(config, os.getenv("BLE_DATA_CHARACTERISTIC_UUID"), ["ble", "data_characteristic_uuid"], DEFAULT_BLE_DATA_CHARACTERISTIC_UUID),
        ble_command_characteristic_uuid=_get(config, os.getenv("BLE_COMMAND_CHARACTERISTIC_UUID"), ["ble", "command_characteristic_uuid"], DEFAULT_BLE_COMMAND_CHARACTERISTIC_UUID),
        ble_scan_timeout_seconds=float(_get(config, os.getenv("BLE_SCAN_TIMEOUT_SECONDS"), ["ble", "scan_timeout_seconds"], DEFAULT_BLE_SCAN_TIMEOUT_SECONDS)),
        ble_connect_timeout_seconds=float(_get(config, os.getenv("BLE_CONNECT_TIMEOUT_SECONDS"), ["ble", "connect_timeout_seconds"], DEFAULT_BLE_CONNECT_TIMEOUT_SECONDS)),
        ble_scan_retry_delay_seconds=float(_get(config, os.getenv("BLE_SCAN_RETRY_DELAY_SECONDS"), ["ble", "scan_retry_delay_seconds"], DEFAULT_BLE_SCAN_RETRY_DELAY_SECONDS)),
        ble_notification_enabled=_to_bool(_get(config, os.getenv("BLE_NOTIFICATION_ENABLED"), ["ble", "notification_enabled"], DEFAULT_BLE_NOTIFICATION_ENABLED)),

        # Payload
        payload_encoding=_get(config, os.getenv("PAYLOAD_ENCODING"), ["payload", "encoding"], DEFAULT_PAYLOAD_ENCODING),
        payload_delimiter=_get(config, os.getenv("PAYLOAD_DELIMITER"), ["payload", "delimiter"], DEFAULT_PAYLOAD_DELIMITER),
        payload_decimals=int(_get(config, os.getenv("PAYLOAD_DECIMALS"), ["payload", "decimals"], DEFAULT_PAYLOAD_DECIMALS)),

        # Aggregation
        aggregation_measurement_interval_seconds=int(_get(config, os.getenv("AGGREGATION_MEASUREMENT_INTERVAL_SECONDS"), ["aggregation", "measurement_interval_seconds"], DEFAULT_AGGREGATION_MEASUREMENT_INTERVAL_SECONDS)),
        aggregation_buffer_window_seconds=int(_get(config, os.getenv("AGGREGATION_BUFFER_WINDOW_SECONDS"), ["aggregation", "buffer_window_seconds"], DEFAULT_AGGREGATION_BUFFER_WINDOW_SECONDS)),
        aggregation_mode=_get(config, os.getenv("AGGREGATION_MODE"), ["aggregation", "mode"], DEFAULT_AGGREGATION_MODE),

        # Commands
        command_led_red=_get(config, os.getenv("COMMAND_LED_RED"), ["commands", "led_red"], DEFAULT_COMMAND_LED_RED),
        command_led_green=_get(config, os.getenv("COMMAND_LED_GREEN"), ["commands", "led_green"], DEFAULT_COMMAND_LED_GREEN),
        command_warn_on=_get(config, os.getenv("COMMAND_WARN_ON"), ["commands", "warn_on"], DEFAULT_COMMAND_WARN_ON),
        command_warn_off=_get(config, os.getenv("COMMAND_WARN_OFF"), ["commands", "warn_off"], DEFAULT_COMMAND_WARN_OFF),

        # Thresholds
        thresholds_temperature_max=float(_get(config, os.getenv("THRESHOLDS_TEMPERATURE_MAX"), ["thresholds", "temperature", "max"], DEFAULT_TEMPERATURE_MAX)),
        thresholds_humidity_max=float(_get(config, os.getenv("THRESHOLDS_HUMIDITY_MAX"), ["thresholds", "humidity", "max"], DEFAULT_HUMIDITY_MAX)),
        thresholds_humidity_min=float(_get(config, os.getenv("THRESHOLDS_HUMIDITY_MIN"), ["thresholds", "humidity", "min"], DEFAULT_HUMIDITY_MIN)),
        thresholds_air_quality_max=float(_get(config, os.getenv("THRESHOLDS_AIR_QUALITY_MAX"), ["thresholds", "air_quality", "max"], DEFAULT_AIR_QUALITY_MAX)),

        # Misc
        allowed_sensor_ids=_to_tuple(_get(config, os.getenv("ALLOWED_SENSOR_IDS"), ["ble", "allowed_sensor_ids"], DEFAULT_ALLOWED_SENSOR_IDS)),
        station_id_prefix=_get(config, os.getenv("STATION_ID_PREFIX"), ["ble", "station_id_prefix"], DEFAULT_STATION_ID_PREFIX),
    )


def _load_yaml(path: str) -> dict[str, Any]:
    """Lädt YAML oder gibt leeres Dict zurück."""
    path_obj = Path(path)
    if not path_obj.exists():
        return {}

    if yaml is None:
        raise RuntimeError("conf.yaml gefunden, aber PyYAML fehlt. Installiere 'pyyaml'.")

    with path_obj.open("r", encoding="utf-8") as f:
        data = yaml.safe_load(f) or {}

    return data if isinstance(data, dict) else {}


def _get(config: dict[str, Any], env: str | None, path: list[str], default: Any) -> Any:
    """Priorität: Env > YAML > Default."""
    if env not in (None, ""):
        return env

    current = config
    for key in path:
        if not isinstance(current, dict) or key not in current:
            return default
        current = current[key]
    return current


def _to_bool(value: Any) -> bool:
    if isinstance(value, bool):
        return value
    return str(value).strip().lower() in {"1", "true", "yes", "on"}


def _to_tuple(value: Any) -> tuple[str, ...]:
    if isinstance(value, (list, tuple, set)):
        return tuple(map(str, value))
    if isinstance(value, str):
        return tuple(part.strip() for part in value.split(",") if part.strip())
    return tuple(map(str, value))