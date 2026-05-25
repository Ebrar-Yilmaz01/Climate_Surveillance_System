"""
Default constants for the Raspberry Pi runtime.

This module collects fallback values for configuration, BLE setup,
database paths, logging, payload formatting, sync intervals,
sensor handling, and threshold defaults.
"""

from pathlib import Path


# Default config file location used when no custom path is provided.
DEFAULT_CONFIG_PATH = Path("conf.yaml")

# Default backend URL for local development.
DEFAULT_BACKEND_BASE_URL = "http://127.0.0.1:8080"

# Default device and room identifiers used before real values are loaded.
DEFAULT_RASPBERRY_PI_ID = 0
DEFAULT_ROOM_ID = "ROOM-UNKNOWN"

# Default path for the local SQLite database.
DEFAULT_DATABASE_PATH = Path("data/rpi.db")

# Default logging configuration.
DEFAULT_LOG_LEVEL = "INFO"
DEFAULT_LOG_FILE_PATH = Path("logs/rpi.log")

# Default BLE device discovery and protocol values.
DEFAULT_BLE_DEVICE_NAME = "ClimateStation"
DEFAULT_BLE_SERVICE_UUID = "12345678-1234-1234-1234-1234567890ab"
DEFAULT_BLE_DATA_CHARACTERISTIC_UUID = "12345678-1234-1234-1234-1234567890ac"
DEFAULT_BLE_COMMAND_CHARACTERISTIC_UUID = "12345678-1234-1234-1234-1234567890ad"

# Default BLE timing and connection behavior.
DEFAULT_BLE_SCAN_TIMEOUT_SECONDS = 5.0
DEFAULT_BLE_CONNECT_TIMEOUT_SECONDS = 10.0
DEFAULT_BLE_SCAN_RETRY_DELAY_SECONDS = 5.0
DEFAULT_BLE_SCAN_RETRY_MAX_SECONDS = 60.0
DEFAULT_BLE_NOTIFICATION_ENABLED = True

# Default payload encoding and formatting settings.
DEFAULT_PAYLOAD_ENCODING = "utf-8"
DEFAULT_PAYLOAD_FORMAT = "csv"
DEFAULT_PAYLOAD_FIELDS = ("temperature", "humidity", "air_quality")
DEFAULT_PAYLOAD_DELIMITER = ","
DEFAULT_PAYLOAD_DECIMALS = 2

# Default aggregation behavior for measurement processing.
DEFAULT_AGGREGATION_MEASUREMENT_INTERVAL_SECONDS = 30
DEFAULT_AGGREGATION_BUFFER_WINDOW_SECONDS = 300
DEFAULT_AGGREGATION_MODE = "average"

# Default synchronization and heartbeat intervals.
DEFAULT_SERVER_UPLOAD_INTERVAL_SECONDS = 60
DEFAULT_PENDING_SYNC_INTERVAL_SECONDS = 5.0
DEFAULT_BACKEND_TIMEOUT_SECONDS = 10.0
DEFAULT_BACKEND_RETRY_MAX_SECONDS = 120.0
DEFAULT_HEARTBEAT_INTERVAL_SECONDS = 30.0

# Default sensor station handling.
DEFAULT_ALLOWED_SENSOR_IDS: tuple[str, ...] = ()
DEFAULT_STATION_ID_PREFIX = "CLIMATE"

