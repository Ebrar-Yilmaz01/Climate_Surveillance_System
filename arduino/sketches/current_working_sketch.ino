#include <ArduinoBLE.h>
#include <Wire.h>
#include <Adafruit_Sensor.h>
#include <Adafruit_BME680.h>
#include "rgb_lcd.h"
#include <string.h>

// ---------------- CONFIG ----------------
#define STATION_ID "ClimateStation"

#define MEASURE_INTERVAL 30000UL
#define DEBOUNCE_MS 20UL
#define BLINK_INTERVAL 500UL

#define SENSOR_RETRY_INTERVAL 3000UL
#define SENSOR_WARMUP_MS 5000UL

#define BTN_NEXT 2
#define BTN_MODE 3
#define BTN_ACK  4

#define RED   A0
#define GREEN A2
#define BLUE  A1

#define CMD_CHAR_SIZE 40
#define DATA_CHAR_SIZE 60

#define MAX_WARNINGS 10
#define MAX_HINTS 10
#define MAX_ERRORS 5
#define DATA_BUFFER_SIZE 20
#define TEXT_SIZE 64
#define DISPLAY_LINE_LEN 16
#define DISPLAY_SCROLL_TEXT_LEN 96
#define DISPLAY_SCROLL_STEP_MS 800UL
#define DISPLAY_SCROLL_START_DELAY_MS 1200UL

// ---------------- OBJECTS ----------------
Adafruit_BME680 bme;
rgb_lcd lcd;

// ---------------- ENUMS ----------------
enum WarningType {
  WARNING_TEMP_HIGH,
  WARNING_TEMP_LOW,
  WARNING_HUM_HIGH,
  WARNING_HUM_LOW,
  WARNING_AIR_OFF,
  WARNING_WEB_DISC,
  WARNING_MSG,
  WARNING_TEST,
  WARNING_UNKNOWN
};

enum ErrorType {
  ERROR_SENSOR_INIT,
  ERROR_SENSOR_RUNTIME,
  ERROR_BLE_INIT,
  ERROR_BLE_DISCONNECT
};

enum DisplayMode {
  MODE_NORMAL,
  MODE_WARNING,
  MODE_ERROR
};

enum ToggleResult {
  TOGGLE_ADDED,
  TOGGLE_REMOVED
};

// ---------------- DATA ----------------
struct Measurement {
  float temp;
  float hum;
  float air;
};

struct Warning {
  WarningType type;
  char message[TEXT_SIZE];
};

struct Hint {
  WarningType type;
  char message[TEXT_SIZE];
};

struct SystemError {
  ErrorType type;
  char message[TEXT_SIZE];
};

struct LedSpec {
  uint8_t r;
  uint8_t g;
  uint8_t b;
  bool blink;
};

struct DebouncedButton {
  uint8_t pin;
  bool lastReading;
  bool stableState;
  unsigned long lastChangeTime;
};

struct DataPacket {
  char payload[DATA_CHAR_SIZE];
  unsigned long capturedAt;
};

Measurement lastMeasurement = {0.0f, 0.0f, 0.0f};
// ---------------- WARNINGS ----------------
Warning warnings[MAX_WARNINGS];
int warningCount = 0;
int warningIndex = 0;

Hint hints[MAX_HINTS];
int hintCount = 0;

// ---------------- ERRORS ----------------
SystemError errors[MAX_ERRORS];
int errorCount = 0;
int errorIndex = 0;

// ---------------- BUFFER ----------------
DataPacket dataBuffer[DATA_BUFFER_SIZE];
int dataHead = 0;
int dataTail = 0;
int dataCount = 0;

// ---------------- UI ----------------
DisplayMode currentMode = MODE_NORMAL;
int normalIndex = 0;
bool displayDirty = true;

// ---------------- SYSTEM FLAGS ----------------
bool sensorInitFault = false;
bool sensorRuntimeFault = false;
bool bleInitFault = false;
bool bleConnectionFault = false;

bool sensorReady = false;
bool sensorRecovering = false;
unsigned long sensorWarmupUntil = 0;
unsigned long sensorLastRetry = 0;

bool bleReady = false;
bool bleConnected = false;
bool bleEverConnected = false;

bool ackNoticeActive = false;
unsigned long ackNoticeUntil = 0;

// ---------------- LED ----------------
bool ledState = true;
unsigned long lastBlink = 0;

// ---------------- BUTTONS ----------------
DebouncedButton btnNext = {BTN_NEXT, HIGH, HIGH, 0};
DebouncedButton btnMode = {BTN_MODE, HIGH, HIGH, 0};
DebouncedButton btnAck  = {BTN_ACK,  HIGH, HIGH, 0};

// ---------------- BLE ----------------
BLEService climateService("12345678-1234-1234-1234-1234567890ab");

BLECharacteristic dataChar(
  "12345678-1234-1234-1234-1234567890ac",
  BLERead | BLENotify,
  DATA_CHAR_SIZE
);

BLECharacteristic commandChar(
  "12345678-1234-1234-1234-1234567890ad",
  BLEWrite,
  CMD_CHAR_SIZE
);

// ---------------- TIMING ----------------
unsigned long lastMeasurementTime = 0;

// ---------------- HELPERS ----------------
void markDisplayDirty() {
  displayDirty = true;
}

int warningDisplaySlots();
bool hasAnyWarningContent();
void addHint(WarningType type, const char *msg);
void syncAfterErrorChange(bool activateErrorMode);
void syncAfterWarningChange(bool activateWarningMode);
size_t boundedStringLength(const char *s, size_t maxLen);
void makeScrollableDisplayLine(const char *src, size_t offset, char *dst, size_t dstSize);

void setLED(uint8_t r, uint8_t g, uint8_t b) {
  analogWrite(RED, r);
  analogWrite(GREEN, g);
  analogWrite(BLUE, b);
}

void copyText(char *dst, size_t dstSize, const char *src) {
  if (dstSize == 0) return;
  snprintf(dst, dstSize, "%s", src);
}

size_t boundedStringLength(const char *s, size_t maxLen) {
  if (s == nullptr) return 0;

  size_t len = 0;
  while (len < maxLen && s[len] != '\0') {
    ++len;
  }
  return len;
}

void makeScrollableDisplayLine(const char *src, size_t offset, char *dst, size_t dstSize) {
  if (dstSize == 0) return;

  const size_t visible = dstSize - 1;
  if (visible == 0) {
    dst[0] = '\0';
    return;
  }

  const size_t srcLen = boundedStringLength(src, DISPLAY_SCROLL_TEXT_LEN);
  const size_t virtualLen = srcLen;

  if (virtualLen == 0) {
    dst[0] = '\0';
    return;
  }

  const size_t start = offset % (virtualLen + 2);
  for (size_t i = 0; i < visible; ++i) {
    const size_t pos = start + i;
    dst[i] = (pos < srcLen) ? src[pos] : ' ';
  }
  dst[visible] = '\0';
}

void makeDisplayLine(char *dst, const char *src) {
  size_t len = strlen(src);
  if (len > DISPLAY_LINE_LEN) len = DISPLAY_LINE_LEN;

  for (size_t i = 0; i < DISPLAY_LINE_LEN; i++) {
    dst[i] = (i < len) ? src[i] : ' ';
  }
  dst[DISPLAY_LINE_LEN] = '\0';
}

bool pollButton(DebouncedButton &button) {
  bool reading = digitalRead(button.pin);

  if (reading != button.lastReading) {
    button.lastReading = reading;
    button.lastChangeTime = millis();
  }

  if ((millis() - button.lastChangeTime) >= DEBOUNCE_MS &&
      reading != button.stableState) {
    button.stableState = reading;
    if (button.stableState == LOW) {
      return true;
    }
  }

  return false;
}

void enterMode(DisplayMode mode) {
  currentMode = mode;
  ledState = true;
  lastBlink = millis();
  markDisplayDirty();
}

DisplayMode nextMode(DisplayMode mode) {
  switch (mode) {
    case MODE_NORMAL:  return MODE_WARNING;
    case MODE_WARNING: return MODE_ERROR;
    case MODE_ERROR:   return MODE_NORMAL;
    default:           return MODE_NORMAL;
  }
}

DisplayMode resolveBaseMode() {
  if (hasAnyWarningContent()) {
    return MODE_WARNING;
  }

  if (errorCount > 0) {
    return MODE_ERROR;
  }

  return MODE_NORMAL;
}

void normalizeWarningIndex() {
  int slots = warningDisplaySlots();

  if (slots <= 0) {
    warningIndex = 0;
    return;
  }

  if (warningIndex < 0 || warningIndex >= slots) {
    warningIndex = 0;
  }
}

void normalizeErrorIndex() {
  if (errorCount <= 0) {
    errorIndex = 0;
    return;
  }

  if (errorIndex < 0 || errorIndex >= errorCount) {
    errorIndex = 0;
  }
}

int findWarningIndex(WarningType type, const char *msg) {
  for (int i = 0; i < warningCount; i++) {
    if (warnings[i].type != type) continue;

    if (type == WARNING_MSG || type == WARNING_UNKNOWN) {
      if (strcmp(warnings[i].message, msg) == 0) return i;
    } else {
      return i;
    }
  }

  return -1;
}

int findErrorIndex(ErrorType type) {
  for (int i = 0; i < errorCount; i++) {
    if (errors[i].type == type) return i;
  }
  return -1;
}

bool sameWarning(const Warning &w, WarningType type, const char *msg) {
  if (w.type != type) return false;

  if (type == WARNING_MSG || type == WARNING_UNKNOWN) {
    return strcmp(w.message, msg) == 0;
  }

  return true;
}


int warningDisplaySlots() {
  return warningCount + hintCount;
}

bool hasAnyWarningContent() {
  return warningDisplaySlots() > 0;
}



void serviceAckNotice() {
  if (ackNoticeActive && millis() >= ackNoticeUntil) {
    ackNoticeActive = false;
    markDisplayDirty();
  }
}


void removeHintAt(int index) {
  if (index < 0 || index >= hintCount) return;

  int removedCombinedIndex = warningCount + index;

  if (index < hintCount - 1) {
    memmove(
      &hints[index],
      &hints[index + 1],
      (hintCount - index - 1) * sizeof(hints[0])
    );
  }

  hintCount--;

  if (warningIndex > removedCombinedIndex) {
    warningIndex--;
  }

  if (warningIndex >= warningDisplaySlots()) {
    warningIndex = (warningDisplaySlots() > 0) ? (warningDisplaySlots() - 1) : 0;
  }

  normalizeWarningIndex();
  if (currentMode == MODE_WARNING) {
    if (warningDisplaySlots() > 0) {
      enterMode(MODE_WARNING);
    } else if (errorCount > 0) {
      enterMode(MODE_ERROR);
    } else {
      enterMode(MODE_NORMAL);
    }
  } else {
    markDisplayDirty();
  }
}

int pushHint(WarningType type, const char *msg) {
  if (hintCount < MAX_HINTS) {
    hints[hintCount].type = type;
    copyText(hints[hintCount].message, sizeof(hints[hintCount].message), msg);
    hintCount++;
    return hintCount - 1;
  }

  memmove(
    &hints[0],
    &hints[1],
    (MAX_HINTS - 1) * sizeof(hints[0])
  );

  hints[MAX_HINTS - 1].type = type;
  copyText(hints[MAX_HINTS - 1].message, sizeof(hints[MAX_HINTS - 1].message), msg);
  hintCount = MAX_HINTS;
  return hintCount - 1;
}

void addHint(WarningType type, const char *msg) {
  int selectedIndex = pushHint(type, msg);
  warningIndex = warningCount + selectedIndex;
  normalizeWarningIndex();
  enterMode(MODE_WARNING);
}

// ---------------- ERROR MANAGEMENT ----------------
void refreshErrors() {
  errorCount = 0;

  if (sensorInitFault && errorCount < MAX_ERRORS) {
    errors[errorCount].type = ERROR_SENSOR_INIT;
    copyText(errors[errorCount].message, sizeof(errors[errorCount].message), "SENSOR_INIT_ERR");
    errorCount++;
  }

  if (sensorRuntimeFault && errorCount < MAX_ERRORS) {
    errors[errorCount].type = ERROR_SENSOR_RUNTIME;
    copyText(errors[errorCount].message, sizeof(errors[errorCount].message), "SENSOR_ERR");
    errorCount++;
  }

  if (bleInitFault && errorCount < MAX_ERRORS) {
    errors[errorCount].type = ERROR_BLE_INIT;
    copyText(errors[errorCount].message, sizeof(errors[errorCount].message), "BLE_INIT_ERR");
    errorCount++;
  }

  if (bleConnectionFault && errorCount < MAX_ERRORS) {
    errors[errorCount].type = ERROR_BLE_DISCONNECT;
    copyText(errors[errorCount].message, sizeof(errors[errorCount].message), "BLE_DISC_ERR");
    errorCount++;
  }

  normalizeErrorIndex();
}

void syncAfterErrorChange(bool activateErrorMode) {
  if (errorCount > 0) {
    if (activateErrorMode) {
      enterMode(MODE_ERROR);
    } else {
      markDisplayDirty();
    }
    return;
  }

  if (currentMode == MODE_ERROR) {
    if (hasAnyWarningContent()) {
      enterMode(MODE_WARNING);
    } else {
      enterMode(MODE_NORMAL);
    }
  } else {
    markDisplayDirty();
  }
}

void syncAfterWarningChange(bool activateWarningMode) {
  if (hasAnyWarningContent()) {
    normalizeWarningIndex();
    if (activateWarningMode) {
      enterMode(MODE_WARNING);
    } else {
      markDisplayDirty();
    }
    return;
  }

  if (currentMode == MODE_WARNING) {
    if (errorCount > 0) {
      enterMode(MODE_ERROR);
    } else {
      enterMode(MODE_NORMAL);
    }
  } else {
    markDisplayDirty();
  }
}

void setSensorInitFault(bool fault) {
  if (sensorInitFault == fault) return;
  sensorInitFault = fault;
  refreshErrors();
  syncAfterErrorChange(fault);
}

void setSensorRuntimeFault(bool fault) {
  if (sensorRuntimeFault == fault) return;
  sensorRuntimeFault = fault;
  refreshErrors();
  syncAfterErrorChange(fault);
}

void setBleInitFault(bool fault) {
  if (bleInitFault == fault) return;
  bleInitFault = fault;
  refreshErrors();
  syncAfterErrorChange(fault);
}

void setBleConnectionFault(bool fault) {
  if (bleConnectionFault == fault) return;
  bleConnectionFault = fault;
  refreshErrors();
  syncAfterErrorChange(fault);
}

// ---------------- WARNING MANAGEMENT ----------------
void removeWarningAt(int index) {
  if (index < 0 || index >= warningCount) return;

  if (index < warningCount - 1) {
    memmove(
      &warnings[index],
      &warnings[index + 1],
      (warningCount - index - 1) * sizeof(warnings[0])
    );
  }

  warningCount--;

  if (warningCount <= 0) {
    warningCount = 0;
    warningIndex = 0;
    syncAfterWarningChange(false);
    return;
  }

  if (warningIndex > index) {
    warningIndex--;
  }

  normalizeWarningIndex();
  syncAfterWarningChange(false);
}

int pushWarning(WarningType type, const char *msg) {
  if (warningCount < MAX_WARNINGS) {
    warnings[warningCount].type = type;
    copyText(warnings[warningCount].message, sizeof(warnings[warningCount].message), msg);
    warningCount++;
    normalizeWarningIndex();
    return warningCount - 1;
  }

  memmove(
    &warnings[0],
    &warnings[1],
    (MAX_WARNINGS - 1) * sizeof(warnings[0])
  );

  warnings[MAX_WARNINGS - 1].type = type;
  copyText(warnings[MAX_WARNINGS - 1].message, sizeof(warnings[MAX_WARNINGS - 1].message), msg);
  warningCount = MAX_WARNINGS;
  warningIndex = warningCount - 1;
  return warningCount - 1;
}

ToggleResult toggleWarning(WarningType type, const char *msg, int &selectedIndex) {
  int existing = findWarningIndex(type, msg);

  if (existing >= 0) {
    removeWarningAt(existing);
    selectedIndex = existing;
    return TOGGLE_REMOVED;
  }

  selectedIndex = pushWarning(type, msg);
  syncAfterWarningChange(true);
  return TOGGLE_ADDED;
}

void clearWarnings() {
  warningCount = 0;
  warningIndex = 0;
  normalizeWarningIndex();
  syncAfterWarningChange(false);
}

// ---------------- DATA BUFFER ----------------
bool queueDataPayload(const char *payload) {
  if (DATA_BUFFER_SIZE <= 0) return false;

  if (dataCount >= DATA_BUFFER_SIZE) {
    dataHead = (dataHead + 1) % DATA_BUFFER_SIZE;
    dataCount--;
  }

  copyText(dataBuffer[dataTail].payload, sizeof(dataBuffer[dataTail].payload), payload);
  dataBuffer[dataTail].capturedAt = millis();
  dataTail = (dataTail + 1) % DATA_BUFFER_SIZE;
  dataCount++;
  return true;
}

bool sendPayloadNow(const char *payload) {
  if (!bleReady || !bleConnected) return false;
  return dataChar.writeValue(payload);
}

void flushDataBuffer() {
  if (!bleReady || !bleConnected) return;

  while (dataCount > 0) {
    DataPacket &pkt = dataBuffer[dataHead];

    if (!sendPayloadNow(pkt.payload)) {
      break;
    }

    dataHead = (dataHead + 1) % DATA_BUFFER_SIZE;
    dataCount--;
  }
}

void storeAndSendMeasurement(const char *payload) {
  queueDataPayload(payload);
  flushDataBuffer();
}

// ---------------- COMMAND PARSER ----------------
WarningType parseCommand(const char *cmd, char *outMsg, size_t outMsgSize) {
  if (strcmp(cmd, "TEMP_HIGH") == 0) {
    copyText(outMsg, outMsgSize, "TEMP_HIGH");
    return WARNING_TEMP_HIGH;
  }

  if (strcmp(cmd, "TEMP_LOW") == 0) {
    copyText(outMsg, outMsgSize, "TEMP_LOW");
    return WARNING_TEMP_LOW;
  }

  if (strcmp(cmd, "HUM_HIGH") == 0) {
    copyText(outMsg, outMsgSize, "HUM_HIGH");
    return WARNING_HUM_HIGH;
  }

  if (strcmp(cmd, "HUM_LOW") == 0) {
    copyText(outMsg, outMsgSize, "HUM_LOW");
    return WARNING_HUM_LOW;
  }

  if (strcmp(cmd, "AIR_OFF") == 0) {
    copyText(outMsg, outMsgSize, "AIR_OFF");
    return WARNING_AIR_OFF;
  }

  if (strcmp(cmd, "WEB_DISC") == 0) {
    copyText(outMsg, outMsgSize, "WEB_DISC");
    return WARNING_WEB_DISC;
  }

  if (strcmp(cmd, "TEST") == 0) {
    copyText(outMsg, outMsgSize, "TEST");
    return WARNING_TEST;
  }

  if (strcmp(cmd, "RESET") == 0) {
    copyText(outMsg, outMsgSize, "RESET");
    return WARNING_UNKNOWN;
  }

  if (strncmp(cmd, "MSG:", 4) == 0) {
    copyText(outMsg, outMsgSize, cmd + 4);
    return WARNING_MSG;
  }

  copyText(outMsg, outMsgSize, cmd);
  return WARNING_UNKNOWN;
}

// ---------------- SENSOR RECOVERY ----------------
bool tryInitializeSensor(bool clearInitFaultOnSuccess) {
  if (!bme.begin(0x77)) {
    return false;
  }

  bme.setGasHeater(320, 150);
  sensorReady = true;
  sensorRecovering = true;
  sensorWarmupUntil = millis() + SENSOR_WARMUP_MS;

  if (clearInitFaultOnSuccess) {
    setSensorInitFault(false);
  }

  return true;
}

void handleSensorFailure() {
  sensorReady = false;
  sensorRecovering = false;
  sensorWarmupUntil = 0;
  sensorLastRetry = millis();

  setSensorRuntimeFault(true);
}

void serviceSensorRecovery() {
  if (sensorReady) return;

  if ((millis() - sensorLastRetry) < SENSOR_RETRY_INTERVAL) {
    return;
  }

  sensorLastRetry = millis();

  if (tryInitializeSensor(true)) {
    // keep runtime fault active until a real, successful post-warmup reading exists
    markDisplayDirty();
  }
}

const char* getAirQualityLabel(float gasResistance) {
  float kOhm = gasResistance / 1000.0f;

  if (kOhm < 50.0f) {
    return "Poor";
  }

  if (kOhm < 100.0f) {
    return "Moderate";
  }

  if (kOhm < 150.0f) {
    return "Normal";
  }

  if (kOhm < 200.0f) {
    return "Good";
  }
  
  return "Great";
}

void formatAirQualityText(char *dst, size_t dstSize, float gasResistance) {
  if (dstSize == 0) {
    return;
  }

  if (gasResistance <= 0.0f) {
    copyText(dst, dstSize, "AQ: --");
    return;
  }

  float kOhm = gasResistance / 1000.0f;
  snprintf(dst, dstSize, "%s (%.0f kOhm)", getAirQualityLabel(gasResistance), kOhm);
}

bool readSensor() {
  if (!sensorReady) {
    return false;
  }

  if (sensorRecovering && millis() < sensorWarmupUntil) {
    return false;
  }

  if (!bme.performReading()) {
    handleSensorFailure();
    return false;
  }

  lastMeasurement.temp = bme.temperature;
  lastMeasurement.hum = bme.humidity;
  lastMeasurement.air = bme.gas_resistance;

  if (sensorRecovering) {
    sensorRecovering = false;
    setSensorRuntimeFault(false);
  } else if (sensorRuntimeFault) {
    setSensorRuntimeFault(false);
  }

  markDisplayDirty();
  return true;
}

// ---------------- DISPLAY TEXT ----------------
void getWarningDisplayText(const Warning &w, char *dst, size_t dstSize) {
  if (dstSize == 0) return;

  switch (w.type) {
    case WARNING_TEMP_HIGH: copyText(dst, dstSize, "Temperature too high"); break;
    case WARNING_TEMP_LOW: copyText(dst, dstSize, "Temperature too low"); break;
    case WARNING_HUM_HIGH:  copyText(dst, dstSize, "Humidity too high"); break;
    case WARNING_HUM_LOW:  copyText(dst, dstSize, "Humidity too low"); break;
    case WARNING_AIR_OFF:  copyText(dst, dstSize, "Bad Airquality :("); break;
    case WARNING_WEB_DISC: copyText(dst, dstSize, "Server disconnected"); break;
    case WARNING_TEST:     copyText(dst, dstSize, "Test-Warning"); break;
    case WARNING_MSG: {
      char tmp[TEXT_SIZE + 4];
      snprintf(tmp, sizeof(tmp), "Hint:%s", w.message);
      copyText(dst, dstSize, tmp);
      break;
    }
    case WARNING_UNKNOWN:
      copyText(dst, dstSize, (w.message[0] != '\0') ? w.message : "UNKNOWN");
      break;
    default:
      copyText(dst, dstSize, "UNKNOWN");
      break;
  }
}

void getErrorDisplayText(const SystemError &e, char *dst, size_t dstSize) {
  if (dstSize == 0) return;

  switch (e.type) {
    case ERROR_SENSOR_INIT:    copyText(dst, dstSize, "No Sensor available"); break;
    case ERROR_SENSOR_RUNTIME: copyText(dst, dstSize, "Sensor disconnected"); break;
    case ERROR_BLE_INIT:       copyText(dst, dstSize, "Initial BLE connection missing. Waiting for connection..."); break;
    case ERROR_BLE_DISCONNECT: copyText(dst, dstSize, "BLE device disconnected. Reconnecting..."); break;
    default:                   copyText(dst, dstSize, "Unexpected error"); break;
  }
}

LedSpec getLedSpecForWarning(const Warning &w) {
  switch (w.type) {
    case WARNING_TEMP_HIGH: return {255, 150, 0, true};     // Orange
    case WARNING_TEMP_LOW: return {255, 150, 0, true};      //Orange
    case WARNING_HUM_HIGH:  return {255, 255, 0, true};     // Yellow
    case WARNING_HUM_LOW:  return {255, 255, 0, true};     // Yellow
    case WARNING_AIR_OFF:  return {255, 0, 0, true};       // Red
    case WARNING_WEB_DISC: return {0, 0, 255, true};       // Blue
    case WARNING_MSG:      return {255, 255, 255, false};  // White
    case WARNING_TEST:     return {0, 255, 0, false};      // Green
    case WARNING_UNKNOWN:  return {255, 255, 255, true};   // White blink
    default:               return {255, 255, 255, true};
  }
}

LedSpec getLedSpecForHint(const Hint &h) {
  switch (h.type) {
    case WARNING_MSG:      return {255, 255, 255, false};  // White
    case WARNING_UNKNOWN:  return {255, 255, 255, true};   // White blink
    default:               return {255, 255, 255, true};
  }
}

LedSpec getLedSpecForError(const SystemError &e) {
  switch (e.type) {
    case ERROR_SENSOR_INIT:    return {255, 0, 0, true};
    case ERROR_SENSOR_RUNTIME: return {255, 0, 0, true};
    case ERROR_BLE_INIT:       return {0, 0, 255, true};
    case ERROR_BLE_DISCONNECT: return {0, 0, 255, true};
    default:                   return {255, 255, 255, true};
  }
}

void composeDisplayLines(char *line1, char *line2) {
  char tmp[64];

  if (ackNoticeActive && millis() < ackNoticeUntil) {
    makeDisplayLine(line1, "Message accepted");
    copyText(line2, DISPLAY_SCROLL_TEXT_LEN + 1, "OK");
    return;
  }

  if (currentMode == MODE_WARNING) {
    int slots = warningDisplaySlots();
    if (slots > 0) {
      if (warningIndex < warningCount) {
        const Warning &w = warnings[warningIndex];
        char warningText[64];
        getWarningDisplayText(w, warningText, sizeof(warningText));

        snprintf(tmp, sizeof(tmp), "Warning %d/%d", warningIndex + 1, warningCount);
        makeDisplayLine(line1, tmp);
        copyText(line2, DISPLAY_SCROLL_TEXT_LEN + 1, warningText);
        return;
      }

      int hintSlot = warningIndex - warningCount;
      if (hintSlot >= 0 && hintSlot < hintCount) {
        const Hint &h = hints[hintSlot];
        char hintText[64];

        snprintf(tmp, sizeof(tmp), "Page %d/%d", hintSlot + 1, hintCount);
        makeDisplayLine(line1, tmp);

        if (h.type == WARNING_MSG) {
          snprintf(hintText, sizeof(hintText), "Hint: %s", h.message[0] ? h.message : "UNKNOWN");
        } else {
          snprintf(hintText, sizeof(hintText), "Message received: %s", h.message[0] ? h.message : "UNKNOWN");
        }
        copyText(line2, DISPLAY_SCROLL_TEXT_LEN + 1, hintText);
        return;
      }
    }

    makeDisplayLine(line1, "Warning");
    copyText(line2, DISPLAY_SCROLL_TEXT_LEN + 1, "No current warn");
    return;
  }

  if (currentMode == MODE_ERROR) {
    if (errorCount <= 0) {
      makeDisplayLine(line1, "Error");
      copyText(line2, DISPLAY_SCROLL_TEXT_LEN + 1, "No current err");
      return;
    }

    const SystemError &e = errors[errorIndex];
    char errorText[64];
    getErrorDisplayText(e, errorText, sizeof(errorText));

    snprintf(tmp, sizeof(tmp), "Error %d/%d", errorIndex + 1, errorCount);
    makeDisplayLine(line1, tmp);
    copyText(line2, DISPLAY_SCROLL_TEXT_LEN + 1, errorText);
    return;
  }

  // MODE_NORMAL
  if (normalIndex == 0) {
    makeDisplayLine(line1, "Temperature");
    snprintf(tmp, sizeof(tmp), "%.1f C", lastMeasurement.temp);
    copyText(line2, DISPLAY_SCROLL_TEXT_LEN + 1, tmp);
  } else if (normalIndex == 1) {
    makeDisplayLine(line1, "Humidity");
    snprintf(tmp, sizeof(tmp), "%.1f %%", lastMeasurement.hum);
    copyText(line2, DISPLAY_SCROLL_TEXT_LEN + 1, tmp);
  } else {
    makeDisplayLine(line1, "Air Quality");
    formatAirQualityText(tmp, sizeof(tmp), lastMeasurement.air);
    copyText(line2, DISPLAY_SCROLL_TEXT_LEN + 1, tmp);
  }
}

void updateDisplay() {
  static char lastSourceLine1[DISPLAY_LINE_LEN + 1] = {0};
  static char lastSourceLine2[DISPLAY_SCROLL_TEXT_LEN + 1] = {0};
  static char lastShownLine1[DISPLAY_LINE_LEN + 1] = {0};
  static char lastShownLine2[DISPLAY_LINE_LEN + 1] = {0};
  static size_t line2ScrollOffset = 0;
  static unsigned long line2NextScrollAt = 0;

  char sourceLine1[DISPLAY_LINE_LEN + 1];
  char sourceLine2[DISPLAY_SCROLL_TEXT_LEN + 1];
  char line2Window[DISPLAY_LINE_LEN + 1];

  composeDisplayLines(sourceLine1, sourceLine2);

  const bool contentChanged = (strncmp(sourceLine1, lastSourceLine1, DISPLAY_LINE_LEN) != 0) ||
                              (strncmp(sourceLine2, lastSourceLine2, DISPLAY_SCROLL_TEXT_LEN) != 0);

  if (contentChanged) {
    memcpy(lastSourceLine1, sourceLine1, DISPLAY_LINE_LEN + 1);
    memcpy(lastSourceLine2, sourceLine2, DISPLAY_SCROLL_TEXT_LEN + 1);
    line2ScrollOffset = 0;
    line2NextScrollAt = millis() + DISPLAY_SCROLL_START_DELAY_MS;
    displayDirty = true;
  }

  const size_t line2Len = boundedStringLength(lastSourceLine2, DISPLAY_SCROLL_TEXT_LEN);
  const bool line2NeedsScroll = line2Len > DISPLAY_LINE_LEN;
  const unsigned long now = millis();
  const bool scrollTickDue = line2NeedsScroll && !contentChanged && (now >= line2NextScrollAt);

  if (!displayDirty && !scrollTickDue) {
    return;
  }

  if (strncmp(lastSourceLine1, lastShownLine1, DISPLAY_LINE_LEN) != 0) {
    lcd.setCursor(0, 0);
    lcd.print(lastSourceLine1);
    memcpy(lastShownLine1, lastSourceLine1, DISPLAY_LINE_LEN + 1);
  }

  if (line2NeedsScroll) {
    if (scrollTickDue) {
      const size_t virtualLen = line2Len + DISPLAY_LINE_LEN;
      line2ScrollOffset = (line2ScrollOffset + 1) % virtualLen;
      line2NextScrollAt = now + DISPLAY_SCROLL_STEP_MS;
    }

    makeScrollableDisplayLine(lastSourceLine2, line2ScrollOffset, line2Window, sizeof(line2Window));
  } else {
    makeDisplayLine(line2Window, lastSourceLine2);
  }

  if (strncmp(line2Window, lastShownLine2, DISPLAY_LINE_LEN) != 0) { 
    lcd.setCursor(0, 1);
    lcd.print(line2Window);
    memcpy(lastShownLine2, line2Window, DISPLAY_LINE_LEN + 1);
  }

  displayDirty = false;
}

// ---------------- LED ----------------
void updateLED() {
  if (currentMode == MODE_WARNING) {
    if (warningDisplaySlots() <= 0) {
      if (errorCount > 0) {
        setLED(255, 0, 0);
      } else {
        setLED(0, 0, 0);
      }
      return;
    }

    LedSpec spec;
    if (warningIndex < warningCount) {
      spec = getLedSpecForWarning(warnings[warningIndex]);
    } else {
      int hintSlot = warningIndex - warningCount;
      if (hintSlot < 0 || hintSlot >= hintCount) {
        setLED(0, 0, 0);
        return;
      }
      spec = getLedSpecForHint(hints[hintSlot]);
    }

    if (!spec.blink) {
      setLED(spec.r, spec.g, spec.b);
      return;
    }

    if (millis() - lastBlink >= BLINK_INTERVAL) {
      lastBlink = millis();
      ledState = !ledState;
    }

    setLED(ledState ? spec.r : 0,
           ledState ? spec.g : 0,
           ledState ? spec.b : 0);
    return;
  }

  if (currentMode == MODE_ERROR) {
    if (errorCount <= 0) {
      if (warningDisplaySlots() > 0) {
        setLED(255, 0, 0);
      } else {
        setLED(0, 0, 0);
      }
      return;
    }

    const SystemError &e = errors[errorIndex];
    LedSpec spec = getLedSpecForError(e);

    if (!spec.blink) {
      setLED(spec.r, spec.g, spec.b);
      return;
    }

    if (millis() - lastBlink >= BLINK_INTERVAL) {
      lastBlink = millis();
      ledState = !ledState;
    }

    setLED(ledState ? spec.r : 0,
           ledState ? spec.g : 0,
           ledState ? spec.b : 0);
    return;
  }

  // MODE_NORMAL
  if (warningDisplaySlots() == 0 && errorCount == 0 && !sensorInitFault && !sensorRuntimeFault && !bleInitFault && !bleConnectionFault) {
    setLED(0, 0, 0);
  } else {
    setLED(255, 0, 0);
  }
}

// ---------------- BLE ----------------
void onConnect(BLEDevice central) {
  (void)central;
  bleConnected = true;
  bleEverConnected = true;

  if (bleInitFault) {
    setBleInitFault(false);
  }

  if (bleConnectionFault) {
    setBleConnectionFault(false);
  }

  Serial.println("BLE connected");
  markDisplayDirty();
  flushDataBuffer();
}

void onDisconnect(BLEDevice central) {
  (void)central;
  bleConnected = false;

  if (bleEverConnected) {
    setBleConnectionFault(true);
  }

  Serial.println("BLE disconnected");
  markDisplayDirty();
}

// ---------------- COMMAND HANDLING ----------------
void handleCommand(char *cmd) {
  for (int i = 0; cmd[i]; i++) {
    if (cmd[i] == '\n' || cmd[i] == '\r') {
      cmd[i] = '\0';
      break;
    }
  }

  if (cmd[0] == '\0') {
    return;
  }

  Serial.print("CMD: ");
  Serial.println(cmd);

  if (strcmp(cmd, "RESET") == 0) {
    clearWarnings();
    updateDisplay();
    updateLED();
    return;
  }

  char msg[TEXT_SIZE] = {0};
  WarningType type = parseCommand(cmd, msg, sizeof(msg));

  if (type == WARNING_MSG || type == WARNING_UNKNOWN) {
    addHint(type, msg);
    updateDisplay();
    updateLED();
    return;
  }

  int selectedIndex = -1;
  ToggleResult result = toggleWarning(type, msg, selectedIndex);

  if (result == TOGGLE_ADDED) {
    warningIndex = selectedIndex;
    enterMode(MODE_WARNING);
  } else {
    normalizeWarningIndex();
    syncAfterWarningChange(false);
  }

  updateDisplay();
  updateLED();
}

// ---------------- UI ACTIONS ----------------
void handleNextButton() {
  if (currentMode == MODE_WARNING) {
    int slots = warningDisplaySlots();
    if (slots > 0) {
      warningIndex = (warningIndex + 1) % slots;
      normalizeWarningIndex();
      ledState = true;
      lastBlink = millis();
      markDisplayDirty();
    }
    updateDisplay();
    updateLED();
    return;
  }

  if (currentMode == MODE_ERROR) {
    if (errorCount > 0) {
      errorIndex = (errorIndex + 1) % errorCount;
      normalizeErrorIndex();
      ledState = true;
      lastBlink = millis();
      markDisplayDirty();
    }
    updateDisplay();
    updateLED();
    return;
  }

  // MODE_NORMAL
  normalIndex = (normalIndex + 1) % 3;
  markDisplayDirty();
  updateDisplay();
  updateLED();
}

void handleModeButton() {
  enterMode(nextMode(currentMode));
  updateDisplay();
  updateLED();
}


void handleAckButton() {
  if (currentMode != MODE_WARNING) {
    return;
  }

  if (warningIndex < warningCount) {
    return; // only hints can be acknowledged locally
  }

  int hintSlot = warningIndex - warningCount;
  if (hintSlot < 0 || hintSlot >= hintCount) {
    return;
  }

  removeHintAt(hintSlot);
  currentMode = resolveBaseMode();
  ackNoticeActive = true;
  ackNoticeUntil = millis() + 5000UL;
  markDisplayDirty();
  updateDisplay();
  updateLED();
}

// ---------------- SETUP ----------------
void setup() {
  Serial.begin(9600);

  pinMode(BTN_NEXT, INPUT_PULLUP);
  pinMode(BTN_MODE, INPUT_PULLUP);
  pinMode(BTN_ACK, INPUT_PULLUP);

  btnNext.lastReading = digitalRead(BTN_NEXT);
  btnNext.stableState = btnNext.lastReading;
  btnNext.lastChangeTime = millis();

  btnMode.lastReading = digitalRead(BTN_MODE);
  btnMode.stableState = btnMode.lastReading;
  btnMode.lastChangeTime = millis();

  btnAck.lastReading = digitalRead(BTN_ACK);
  btnAck.stableState = btnAck.lastReading;
  btnAck.lastChangeTime = millis();

  pinMode(RED, OUTPUT);
  pinMode(GREEN, OUTPUT);
  pinMode(BLUE, OUTPUT);

  lcd.begin(16, 2);
  lcd.clear();

  // Sensor init
  if (tryInitializeSensor(false)) {
    setSensorInitFault(false);
    sensorLastRetry = 0;
  } else {
    sensorReady = false;
    sensorRecovering = false;
    sensorWarmupUntil = 0;
    sensorLastRetry = millis();
    setSensorInitFault(true);
  }

  // BLE init
  if (BLE.begin()) {
    bleReady = true;
    bleEverConnected = false;

    BLE.setLocalName(STATION_ID);
    BLE.setAdvertisedService(climateService);

    BLE.setEventHandler(BLEConnected, onConnect);
    BLE.setEventHandler(BLEDisconnected, onDisconnect);

    climateService.addCharacteristic(dataChar);
    climateService.addCharacteristic(commandChar);

    BLE.addService(climateService);
    BLE.advertise();

    // Start in BLE init/error state until the first successful connection.
    setBleConnectionFault(false);
    setBleInitFault(true);
  } else {
    bleReady = false;
    setBleInitFault(true);
  }

  lastMeasurementTime = millis() - MEASURE_INTERVAL;

  if (errorCount > 0) {
    enterMode(MODE_ERROR);
  } else {
    enterMode(MODE_NORMAL);
  }

  updateDisplay();
  updateLED();
}

// ---------------- LOOP ----------------
void loop() {
  if (bleReady) {
    BLE.poll();

    if (bleEverConnected && !bleConnected && !bleConnectionFault) {
      setBleConnectionFault(true);
    }

    if (commandChar.written()) {
      char buf[CMD_CHAR_SIZE + 1];
      int len = commandChar.readValue((uint8_t *)buf, CMD_CHAR_SIZE);
      if (len > 0) {
        buf[len] = '\0';
        handleCommand(buf);
      }
    }
  }

  serviceSensorRecovery();
  serviceAckNotice();

  if (pollButton(btnNext)) {
    handleNextButton();
  }

  if (pollButton(btnMode)) {
    handleModeButton();
  }

  if (pollButton(btnAck)) {
    handleAckButton();
  }

  if ((millis() - lastMeasurementTime) >= MEASURE_INTERVAL) {
    if (readSensor()) {
      char payload[DATA_CHAR_SIZE];
      snprintf(payload, sizeof(payload),
               "%s|%.1f,%.1f,%.0f",
               STATION_ID,
               lastMeasurement.temp,
               lastMeasurement.hum,
               lastMeasurement.air);

      storeAndSendMeasurement(payload);
      Serial.println(payload);
      markDisplayDirty();
    }

    lastMeasurementTime = millis();
  }

  flushDataBuffer();
  updateLED();
  updateDisplay();
}