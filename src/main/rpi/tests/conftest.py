from __future__ import annotations

import sys
import types

threshold_module = types.ModuleType("app.services.thresholds.threshold_service")
arduino_module = types.ModuleType("main.rpi.app.services.alerts.arduino_alert_service")


class ThresholdService:
    pass


class ArduinoAlertService:
    pass


threshold_module.ThresholdService = ThresholdService
arduino_module.ArduinoAlertService = ArduinoAlertService

sys.modules["app.services.thresholds.threshold_service"] = threshold_module
sys.modules["main.rpi.app.services.alerts.arduino_alert_service"] = arduino_module