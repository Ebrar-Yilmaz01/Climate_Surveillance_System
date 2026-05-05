from __future__ import annotations

import os
from dataclasses import dataclass
from pathlib import Path

try:
    import yaml
except ImportError:  # optional until PyYAML is added
    yaml = None


@dataclass(slots=True)
class Settings:
    log_level: str
    db_path: str
    room_id: str | None
    raspberry_pi_id: str | None
    webserver_base_url: str | None
    allowed_sensor_ids: set[str]
    scan_retry_delay_seconds: float


DEFAULT_CONFIG_PATH = "conf.yaml"


def load_settings(config_path: str | None = None) -> Settings:
    config = _load_yaml_config(config_path or os.getenv("CONFIG_PATH", DEFAULT_CONFIG_PATH))

    log_level = _get_value(config, os.getenv("LOG_LEVEL"), ["logging", "level"], "INFO")
    db_path = _get_value(config, os.getenv("DB_PATH"), ["database", "path"], "data/rpi.db")
    room_id = _get_value(config, os.getenv("ROOM_ID"), ["raspberry_pi", "room_id"], None)
    raspberry_pi_id = _get_value(config, os.getenv("RASPBERRY_PI_ID"), ["raspberry_pi", "id"], None)
    webserver_base_url = _get_value(config, os.getenv("WEBSERVER_BASE_URL"), ["server", "base_url"], None)
    scan_retry_delay_seconds = float(
        _get_value(config, os.getenv("SCAN_RETRY_DELAY_SECONDS"), ["ble", "scan_retry_delay_seconds"], 5.0)
    )

    allowed_sensor_ids_raw = _get_value(
        config,
        os.getenv("ALLOWED_SENSOR_IDS"),
        ["ble", "allowed_sensor_ids"],
        [],
    )
    allowed_sensor_ids = _normalize_sensor_ids(allowed_sensor_ids_raw)

    return Settings(
        log_level=str(log_level).upper(),
        db_path=str(db_path),
        room_id=str(room_id) if room_id is not None else None,
        raspberry_pi_id=str(raspberry_pi_id) if raspberry_pi_id is not None else None,
        webserver_base_url=str(webserver_base_url) if webserver_base_url is not None else None,
        allowed_sensor_ids=allowed_sensor_ids,
        scan_retry_delay_seconds=scan_retry_delay_seconds,
    )


def _load_yaml_config(config_path: str) -> dict:
    path = Path(config_path)
    if not path.exists():
        return {}

    if yaml is None:
        raise RuntimeError(
            "conf.yaml found, but PyYAML is not installed. Add pyyaml to requirements.txt or remove the config file."
        )

    with path.open("r", encoding="utf-8") as file:
        data = yaml.safe_load(file) or {}

    if not isinstance(data, dict):
        raise ValueError("Configuration file must contain a YAML object at the top level")

    return data


def _get_value(config: dict, env_value: str | None, path: list[str], default):
    if env_value not in (None, ""):
        return env_value

    current = config
    for key in path:
        if not isinstance(current, dict) or key not in current:
            return default
        current = current[key]
    return current


def _normalize_sensor_ids(value: str | list[str] | None) -> set[str]:
    if value is None:
        return set()

    if isinstance(value, str):
        return {item.strip() for item in value.split(",") if item.strip()}

    if isinstance(value, list):
        return {str(item).strip() for item in value if str(item).strip()}

    raise ValueError("allowed_sensor_ids must be a comma-separated string or YAML list")