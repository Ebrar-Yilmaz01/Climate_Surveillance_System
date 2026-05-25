"""
Settings loading and configuration helpers for the Raspberry Pi runtime.

This module loads runtime settings from environment variables, YAML
configuration, and default constants, and converts them into a typed
settings object used by the application.
"""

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
    DEFAULT_BACKEND_BASE_URL,
    DEFAULT_SERVER_UPLOAD_INTERVAL_SECONDS,
    DEFAULT_PENDING_SYNC_INTERVAL_SECONDS,
    DEFAULT_BACKEND_TIMEOUT_SECONDS,
    DEFAULT_HEARTBEAT_INTERVAL_SECONDS,
    DEFAULT_RASPBERRY_PI_ID,
    DEFAULT_ROOM_ID,
    DEFAULT_DATABASE_PATH,
    DEFAULT_LOG_LEVEL,
    DEFAULT_LOG_FILE_PATH,
    DEFAULT_BLE_DEVICE_NAME,
    DEFAULT_BLE_SERVICE_UUID,
    DEFAULT_BLE_DATA_CHARACTERISTIC_UUID,
    DEFAULT_BLE_COMMAND_CHARACTERISTIC_UUID,
    DEFAULT_BLE_SCAN_TIMEOUT_SECONDS,
    DEFAULT_BLE_CONNECT_TIMEOUT_SECONDS,
    DEFAULT_BLE_SCAN_RETRY_DELAY_SECONDS,
    DEFAULT_BLE_SCAN_RETRY_MAX_SECONDS,
    DEFAULT_BACKEND_RETRY_MAX_SECONDS,
    DEFAULT_BLE_NOTIFICATION_ENABLED,
    DEFAULT_PAYLOAD_ENCODING,
    DEFAULT_PAYLOAD_DELIMITER,
    DEFAULT_PAYLOAD_DECIMALS,
    DEFAULT_AGGREGATION_MEASUREMENT_INTERVAL_SECONDS,
    DEFAULT_AGGREGATION_BUFFER_WINDOW_SECONDS,
    DEFAULT_AGGREGATION_MODE,
    DEFAULT_TEMPERATURE_MAX,
    DEFAULT_HUMIDITY_MAX,
    DEFAULT_HUMIDITY_MIN,
    DEFAULT_AIR_QUALITY_MAX,
    DEFAULT_ALLOWED_SENSOR_IDS,
    DEFAULT_STATION_ID_PREFIX,
)


@dataclass(slots=True)
class Settings:
    """
    Typed runtime configuration for the Raspberry Pi application.
    """

    backend_base_url: str
    server_upload_interval_seconds: int
    pending_sync_interval_seconds: float
    backend_timeout_seconds: float
    heartbeat_interval_seconds: float

    raspberry_pi_id: int
    room_id: str

    database_path: Path
    log_level: str
    log_file_path: Path

    ble_device_name: str
    ble_service_uuid: str
    ble_data_characteristic_uuid: str
    ble_command_characteristic_uuid: str
    ble_scan_timeout_seconds: float
    ble_connect_timeout_seconds: float
    ble_scan_retry_delay_seconds: float
    ble_scan_retry_max_seconds: float
    backend_retry_max_seconds: float
    ble_notification_enabled: bool

    payload_encoding: str
    payload_delimiter: str
    payload_decimals: int

    aggregation_measurement_interval_seconds: int
    aggregation_buffer_window_seconds: int
    aggregation_mode: str

    allowed_sensor_ids: tuple[str, ...]
    station_id_prefix: str


def load_settings(config_path: str | None = None) -> Settings:
    """
    Loads the effective application settings.

    Settings are resolved from environment variables first, then from the
    YAML config file, and finally from built-in default values.

    :param config_path: optional custom path to the YAML config file
    :return: fully resolved settings object
    """
    path = config_path or os.getenv("CONFIG_PATH") or str(DEFAULT_CONFIG_PATH)
    config = _load_yaml(path)

    return Settings(
        backend_base_url=_get(
            config,
            os.getenv("BACKEND_BASE_URL"),
            ["server", "base_url"],
            DEFAULT_BACKEND_BASE_URL,
        ),
        server_upload_interval_seconds=int(_get(
            config,
            os.getenv("SERVER_UPLOAD_INTERVAL_SECONDS"),
            ["server", "upload_interval_seconds"],
            DEFAULT_SERVER_UPLOAD_INTERVAL_SECONDS,
        )),
        pending_sync_interval_seconds=float(_get(
            config,
            os.getenv("PENDING_SYNC_INTERVAL_SECONDS"),
            ["server", "pending_sync_interval_seconds"],
            DEFAULT_PENDING_SYNC_INTERVAL_SECONDS,
        )),
        backend_timeout_seconds=float(_get(
            config,
            os.getenv("BACKEND_TIMEOUT_SECONDS"),
            ["server", "timeout_seconds"],
            DEFAULT_BACKEND_TIMEOUT_SECONDS,
        )),
        heartbeat_interval_seconds=float(_get(
            config,
            os.getenv("HEARTBEAT_INTERVAL_SECONDS"),
            ["server", "heartbeat_interval_seconds"],
            DEFAULT_HEARTBEAT_INTERVAL_SECONDS,
        )),

        raspberry_pi_id=int(_get(
            config,
            os.getenv("RASPBERRY_PI_ID"),
            ["raspberry_pi", "id"],
            DEFAULT_RASPBERRY_PI_ID,
        )),
        room_id=_get(
            config,
            os.getenv("ROOM_ID"),
            ["raspberry_pi", "room_id"],
            DEFAULT_ROOM_ID,
        ),

        database_path=Path(_get(
            config,
            os.getenv("DB_PATH"),
            ["database", "path"],
            DEFAULT_DATABASE_PATH,
        )),
        log_level=_get(
            config,
            os.getenv("LOG_LEVEL"),
            ["logging", "level"],
            DEFAULT_LOG_LEVEL,
        ).upper(),
        log_file_path=Path(_get(
            config,
            os.getenv("LOG_FILE_PATH"),
            ["logging", "file_path"],
            DEFAULT_LOG_FILE_PATH,
        )),

        ble_device_name=_get(
            config,
            os.getenv("BLE_DEVICE_NAME"),
            ["ble", "device_name"],
            DEFAULT_BLE_DEVICE_NAME,
        ),
        ble_service_uuid=_get(
            config,
            os.getenv("BLE_SERVICE_UUID"),
            ["ble", "service_uuid"],
            DEFAULT_BLE_SERVICE_UUID,
        ),
        ble_data_characteristic_uuid=_get(
            config,
            os.getenv("BLE_DATA_CHARACTERISTIC_UUID"),
            ["ble", "data_characteristic_uuid"],
            DEFAULT_BLE_DATA_CHARACTERISTIC_UUID,
        ),
        ble_command_characteristic_uuid=_get(
            config,
            os.getenv("BLE_COMMAND_CHARACTERISTIC_UUID"),
            ["ble", "command_characteristic_uuid"],
            DEFAULT_BLE_COMMAND_CHARACTERISTIC_UUID,
        ),
        ble_scan_timeout_seconds=float(_get(
            config,
            os.getenv("BLE_SCAN_TIMEOUT_SECONDS"),
            ["ble", "scan_timeout_seconds"],
            DEFAULT_BLE_SCAN_TIMEOUT_SECONDS,
        )),
        ble_connect_timeout_seconds=float(_get(
            config,
            os.getenv("BLE_CONNECT_TIMEOUT_SECONDS"),
            ["ble", "connect_timeout_seconds"],
            DEFAULT_BLE_CONNECT_TIMEOUT_SECONDS,
        )),
        ble_scan_retry_delay_seconds=float(_get(
            config,
            os.getenv("BLE_SCAN_RETRY_DELAY_SECONDS"),
            ["ble", "scan_retry_delay_seconds"],
            DEFAULT_BLE_SCAN_RETRY_DELAY_SECONDS,
        )),
        ble_scan_retry_max_seconds=float(_get(
            config,
            os.getenv("BLE_SCAN_RETRY_MAX_SECONDS"),
            ["ble", "scan_retry_max_seconds"],
            DEFAULT_BLE_SCAN_RETRY_MAX_SECONDS,
        )),
        backend_retry_max_seconds=float(_get(
            config,
            os.getenv("BACKEND_RETRY_MAX_SECONDS"),
            ["server", "retry_max_seconds"],
            DEFAULT_BACKEND_RETRY_MAX_SECONDS,
        )),
        ble_notification_enabled=_to_bool(_get(
            config,
            os.getenv("BLE_NOTIFICATION_ENABLED"),
            ["ble", "notification_enabled"],
            DEFAULT_BLE_NOTIFICATION_ENABLED,
        )),

        payload_encoding=_get(
            config,
            os.getenv("PAYLOAD_ENCODING"),
            ["payload", "encoding"],
            DEFAULT_PAYLOAD_ENCODING,
        ),
        payload_delimiter=_get(
            config,
            os.getenv("PAYLOAD_DELIMITER"),
            ["payload", "delimiter"],
            DEFAULT_PAYLOAD_DELIMITER,
        ),
        payload_decimals=int(_get(
            config,
            os.getenv("PAYLOAD_DECIMALS"),
            ["payload", "decimals"],
            DEFAULT_PAYLOAD_DECIMALS,
        )),

        aggregation_measurement_interval_seconds=int(_get(
            config,
            os.getenv("AGGREGATION_MEASUREMENT_INTERVAL_SECONDS"),
            ["aggregation", "measurement_interval_seconds"],
            DEFAULT_AGGREGATION_MEASUREMENT_INTERVAL_SECONDS,
        )),
        aggregation_buffer_window_seconds=int(_get(
            config,
            os.getenv("AGGREGATION_BUFFER_WINDOW_SECONDS"),
            ["aggregation", "buffer_window_seconds"],
            DEFAULT_AGGREGATION_BUFFER_WINDOW_SECONDS,
        )),
        aggregation_mode=_get(
            config,
            os.getenv("AGGREGATION_MODE"),
            ["aggregation", "mode"],
            DEFAULT_AGGREGATION_MODE,
        ),

        allowed_sensor_ids=_to_tuple(_get(
            config,
            os.getenv("ALLOWED_SENSOR_IDS"),
            ["ble", "allowed_sensor_ids"],
            DEFAULT_ALLOWED_SENSOR_IDS,
        )),
        station_id_prefix=_get(
            config,
            os.getenv("STATION_ID_PREFIX"),
            ["ble", "station_id_prefix"],
            DEFAULT_STATION_ID_PREFIX,
        ),
    )


def _load_yaml(path: str) -> dict[str, Any]:
    """
    Loads the YAML configuration file if it exists.

    If the file does not exist, an empty config is returned. If the file
    exists but PyYAML is not installed, a runtime error is raised.

    :param path: path to the YAML config file
    :return: loaded configuration dictionary
    """
    path_obj = Path(path)
    if not path_obj.exists():
        return {}

    if yaml is None:
        raise RuntimeError("conf.yaml gefunden, aber PyYAML fehlt. Installiere 'pyyaml'.")

    with path_obj.open("r", encoding="utf-8") as f:
        data = yaml.safe_load(f) or {}

    return data if isinstance(data, dict) else {}


def _get(config: dict[str, Any], env: str | None, path: list[str], default: Any) -> Any:
    """
    Resolves a configuration value from environment, YAML, or default.

    Environment values take precedence over YAML config values. If neither
    source provides a value, the default is returned.

    :param config: loaded YAML configuration
    :param env: environment variable value
    :param path: nested YAML path to resolve
    :param default: fallback value
    :return: resolved configuration value
    """
    if env not in (None, ""):
        return env

    current = config
    for key in path:
        if not isinstance(current, dict) or key not in current:
            return default
        current = current[key]
    return current


def _to_bool(value: Any) -> bool:
    """
    Converts a configuration value to a boolean.

    :param value: raw configuration value
    :return: boolean representation of the value
    """
    if isinstance(value, bool):
        return value
    return str(value).strip().lower() in {"1", "true", "yes", "on"}


def _to_tuple(value: Any) -> tuple[str, ...]:
    """
    Converts a configuration value to a tuple of strings.

    Lists, tuples, and sets are converted directly. Strings are split by
    comma and normalized by trimming whitespace.

    :param value: raw configuration value
    :return: tuple representation of the value
    """
    if isinstance(value, (list, tuple, set)):
        return tuple(map(str, value))
    if isinstance(value, str):
        return tuple(part.strip() for part in value.split(",") if part.strip())
    return tuple(map(str, value))