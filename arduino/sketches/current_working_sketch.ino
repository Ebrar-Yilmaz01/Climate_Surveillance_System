#include <ArduinoBLE.h>
#include <Wire.h>
#include <Adafruit_Sensor.h>
#include <Adafruit_BME680.h>
#include "rgb_lcd.h"
#include <string.h>

// ---------------- CONFIG ----------------

#define STATION_ID "ClimateStation"

/*
  Key configuration values for measurement interval, debouncing, BLE buffer, LCD behavior among many others.
*/

#define MEASURE_INTERVAL 30000UL
#define DEBOUNCE_MS 20UL
#define BLINK_INTERVAL 500UL

#define SENSOR_RETRY_INTERVAL 2500UL
#define SENSOR_WARMUP_MS 5000UL

// Hardware pins for button operation.
#define BTN_NEXT 2
#define BTN_MODE 3
#define BTN_ACK  4

// Hardware pins for LED color allocation.
#define RED   A0
#define GREEN A2
#define BLUE  A1

#define CMD_CHAR_SIZE 40
#define DATA_CHAR_SIZE 60

// LCD display values
#define MAX_WARNINGS 10
#define MAX_HINTS 10
#define MAX_ERRORS 5
#define DATA_BUFFER_SIZE 20
#define TEXT_SIZE 64
#define DISPLAY_LINE_LEN 16
#define DISPLAY_SCROLL_TEXT_LEN 96
#define DISPLAY_SCROLL_STEP_MS 1000UL
#define DISPLAY_SCROLL_START_DELAY_MS 1500UL


// ---------------- OBJECTS ----------------
Adafruit_BME680 bme;
rgb_lcd lcd;


// ---------------- ENUMS ----------------
enum WarningType {
  WARNING_TEMP_HIGH1,
  WARNING_TEMP_HIGH2,
  WARNING_TEMP_HIGH3,
  WARNING_TEMP_LOW1,
  WARNING_TEMP_LOW2,
  WARNING_TEMP_LOW3,
  WARNING_HUM_HIGH1,
  WARNING_HUM_HIGH2,
  WARNING_HUM_HIGH3,
  WARNING_HUM_LOW1,
  WARNING_HUM_LOW2,
  WARNING_HUM_LOW3,
  WARNING_AIR_OFF1,
  WARNING_AIR_OFF2,
  WARNING_AIR_OFF3,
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

// Cached value for the latest successful sensor measurement.
Measurement lastMeasurement = {0.0f, 0.0f, 0.0f};


// ---------------- WARNINGS ----------------

// Active warnings shown and stored in warning mode.
Warning warnings[MAX_WARNINGS];
int warningCount = 0;
int warningIndex = 0;

// Active shints shown and stored in warning mode.
Hint hints[MAX_HINTS];
int hintCount = 0;


// ---------------- ERRORS ----------------

// Technical errors derived from sensor and BLE fault flags. Also shown in error mode.
SystemError errors[MAX_ERRORS];
int errorCount = 0;
int errorIndex = 0;


// ---------------- BUFFER ----------------

// Ring buffer for outgoing measurements during short connection interruptions with predefined size.
DataPacket dataBuffer[DATA_BUFFER_SIZE];
int dataHead = 0;
int dataTail = 0;
int dataCount = 0;


// ---------------- UI ----------------

// Current display mode and paging state for the LCD.
DisplayMode currentMode = MODE_NORMAL;
int normalIndex = 0;
bool displayDirty = true;


// ---------------- SYSTEM FLAGS ----------------

// Fault and connection flags used to drive the UI and recovery logic.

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

// Tracks the on/off phase for blinking indicators.
bool ledState = true;
unsigned long lastBlink = 0;


// ---------------- BUTTONS ----------------

// Button state containers used by the debounce logic.
DebouncedButton btnNext = {BTN_NEXT, HIGH, HIGH, 0};
DebouncedButton btnMode = {BTN_MODE, HIGH, HIGH, 0};
DebouncedButton btnAck  = {BTN_ACK,  HIGH, HIGH, 0};


// ---------------- BLE ----------------

// Custom BLE service used to publish measurements and receive commands. Can be adapted manually before flashing the arduino.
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

// Timestamp of the last sensor measurement.
unsigned long lastMeasurementTime = 0;


// ---------------- HELPERS ----------------

// Marks the LCD content as stale so the next UI refresh redraws the screen.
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

// Writes the current RGB value directly to the LED pins.
void setLED(uint8_t r, uint8_t g, uint8_t b) {
  analogWrite(RED, r);
  analogWrite(GREEN, g);
  analogWrite(BLUE, b);
}

// Safe string copy helper for fixed-size buffers used throughout the station.
void copyText(char *dst, size_t dstSize, const char *src) {
  if (dstSize == 0) return;
  snprintf(dst, dstSize, "%s", src);
}

// Measures string length without reading beyond the configured maximum.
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

// Creates one visible window of a longer text so it can scroll across the 16x2 LCD.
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

// Pads or truncates a string so it fits exactly into one LCD line.
void makeDisplayLine(char *dst, const char *src) {
  size_t len = strlen(src);
  if (len > DISPLAY_LINE_LEN) len = DISPLAY_LINE_LEN;

  for (size_t i = 0; i < DISPLAY_LINE_LEN; i++) {
    dst[i] = (i < len) ? src[i] : ' ';
  }
  dst[DISPLAY_LINE_LEN] = '\0';
}

// Debounces one hardware button and returns true only on a stable press edge.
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

// Switches the active UI mode and forces the display to refresh.
void enterMode(DisplayMode mode) {
  currentMode = mode;
  ledState = true;
  lastBlink = millis();
  markDisplayDirty();
}

// Cycles through the top-level display states: normal, warning, and error.
DisplayMode nextMode(DisplayMode mode) {
  switch (mode) {
    case MODE_NORMAL:  return MODE_WARNING;
    case MODE_WARNING: return MODE_ERROR;
    case MODE_ERROR:   return MODE_NORMAL;
    default:           return MODE_NORMAL;
  }
}

// Chooses the default mode based on the current system state.
DisplayMode resolveBaseMode() {
  if (hasAnyWarningContent()) {
    return MODE_WARNING;
  }

  if (errorCount > 0) {
    return MODE_ERROR;
  }

  return MODE_NORMAL;
}

// Keeps the warning/hint index within the valid range after list updates.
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

// Keeps the error index within the valid range after list updates.
void normalizeErrorIndex() {
  if (errorCount <= 0) {
    errorIndex = 0;
    return;
  }

  if (errorIndex < 0 || errorIndex >= errorCount) {
    errorIndex = 0;
  }
}

// Searches for an existing warning so identical entries are not duplicated and can be removed if return value is >= 0 later on.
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

// Warning mode pages consist of active warnings plus locally stored hints.
int warningDisplaySlots() {
  return warningCount + hintCount;
}

// Returns true if warning mode has at least one page to show.
bool hasAnyWarningContent() {
  return warningDisplaySlots() > 0;
}

// Clears the temporary "acknowledged" banner after its timeout expires.
void serviceAckNotice() {
  if (ackNoticeActive && millis() >= ackNoticeUntil) {
    ackNoticeActive = false;
    markDisplayDirty();
  }
}

// Removes one hint and compacts the list so the remaining pages stay contiguous.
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

// Appends a new hint; if the hint buffer is full, the oldest entry is dropped.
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


// Stores a received message as a local hint and immediately opens warning mode.
void addHint(WarningType type, const char *msg) {
  int selectedIndex = pushHint(type, msg);
  warningIndex = warningCount + selectedIndex;
  normalizeWarningIndex();
  enterMode(MODE_WARNING);
}


// ---------------- ERROR MANAGEMENT ----------------

// Rebuilds the visible error list from the current fault flags.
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

// Keeps the UI consistent after an error flag changes.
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

// Keeps the UI consistent after the warning list changes.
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

// Updates the sensor initialization fault flag and refreshes the error list.
void setSensorInitFault(bool fault) {
  if (sensorInitFault == fault) return;
  sensorInitFault = fault;
  refreshErrors();
  syncAfterErrorChange(fault);
}

// Updates the runtime sensor fault flag and refreshes the error list.
void setSensorRuntimeFault(bool fault) {
  if (sensorRuntimeFault == fault) return;
  sensorRuntimeFault = fault;
  refreshErrors();
  syncAfterErrorChange(fault);
}

// Updates the BLE initialization fault flag and refreshes the error list.
void setBleInitFault(bool fault) {
  if (bleInitFault == fault) return;
  bleInitFault = fault;
  refreshErrors();
  syncAfterErrorChange(fault);
}

// Updates the BLE disconnection fault flag and refreshes the error list.
void setBleConnectionFault(bool fault) {
  if (bleConnectionFault == fault) return;
  bleConnectionFault = fault;
  refreshErrors();
  syncAfterErrorChange(fault);
}


// ---------------- WARNING MANAGEMENT ----------------

// Removes a warning from the list and shifts later entries forward.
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

// Appends a new warning; if the buffer is full, the oldest warning is discarded.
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

// Toggles one warning on or off depending on whether it already exists.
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

// Clears all active warnings and returns the station to its base state.
void clearWarnings() {
  warningCount = 0;
  warningIndex = 0;
  normalizeWarningIndex();
  syncAfterWarningChange(false);
}


// ---------------- DATA BUFFER ----------------

// Stores outgoing measurements locally so short BLE outages do not lose data.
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

// Sends one measurement immediately, but only while a BLE connection is active.
bool sendPayloadNow(const char *payload) {
  if (!bleReady || !bleConnected) return false;
  return dataChar.writeValue(payload);
}

// Tries to send all buffered measurements in FIFO order.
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

// Queues the new measurement first and then tries to transmit everything currently buffered.
void storeAndSendMeasurement(const char *payload) {
  queueDataPayload(payload);
  flushDataBuffer();
}


// ---------------- COMMAND PARSER ----------------

// Translates incoming BLE commands into internal warning or hint types.
WarningType parseCommand(const char *cmd, char *outMsg, size_t outMsgSize) {
  if (strcmp(cmd, "TEMP_HIGH1") == 0) {
    copyText(outMsg, outMsgSize, "TEMP_HIGH");
    return WARNING_TEMP_HIGH1;
  }

  if (strcmp(cmd, "TEMP_HIGH2") == 0) {
    copyText(outMsg, outMsgSize, "TEMP_HIGH");
    return WARNING_TEMP_HIGH2;
  }

  if (strcmp(cmd, "TEMP_HIGH3") == 0) {
    copyText(outMsg, outMsgSize, "TEMP_HIGH");
    return WARNING_TEMP_HIGH3;
  }

  if (strcmp(cmd, "TEMP_LOW1") == 0) {
    copyText(outMsg, outMsgSize, "TEMP_LOW");
    return WARNING_TEMP_LOW1;
  }

  if (strcmp(cmd, "TEMP_LOW2") == 0) {
    copyText(outMsg, outMsgSize, "TEMP_LOW");
    return WARNING_TEMP_LOW2;
  }

  if (strcmp(cmd, "TEMP_LOW3") == 0) {
    copyText(outMsg, outMsgSize, "TEMP_LOW");
    return WARNING_TEMP_LOW3;
  }

  if (strcmp(cmd, "HUM_HIGH1") == 0) {
    copyText(outMsg, outMsgSize, "HUM_HIGH");
    return WARNING_HUM_HIGH1;
  }

  if (strcmp(cmd, "HUM_HIGH2") == 0) {
    copyText(outMsg, outMsgSize, "HUM_HIGH");
    return WARNING_HUM_HIGH2;
  }

  if (strcmp(cmd, "HUM_HIGH3") == 0) {
    copyText(outMsg, outMsgSize, "HUM_HIGH");
    return WARNING_HUM_HIGH3;
  }

  if (strcmp(cmd, "HUM_LOW1") == 0) {
    copyText(outMsg, outMsgSize, "HUM_LOW");
    return WARNING_HUM_LOW1;
  }

  if (strcmp(cmd, "HUM_LOW2") == 0) {
    copyText(outMsg, outMsgSize, "HUM_LOW");
    return WARNING_HUM_LOW2;
  }

  if (strcmp(cmd, "HUM_LOW3") == 0) {
    copyText(outMsg, outMsgSize, "HUM_LOW");
    return WARNING_HUM_LOW3;
  }

  if (strcmp(cmd, "AIR_OFF1") == 0) {
    copyText(outMsg, outMsgSize, "AIR_OFF");
    return WARNING_AIR_OFF1;
  }

  if (strcmp(cmd, "AIR_OFF2") == 0) {
    copyText(outMsg, outMsgSize, "AIR_OFF");
    return WARNING_AIR_OFF2;
  }

  if (strcmp(cmd, "AIR_OFF3") == 0) {
    copyText(outMsg, outMsgSize, "AIR_OFF");
    return WARNING_AIR_OFF3;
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

// Tries to initialize the BME680 and starts a warm-up phase after success.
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

// Marks the sensor as failed so recovery can restart from a clean state.
void handleSensorFailure() {
  sensorReady = false;
  sensorRecovering = false;
  sensorWarmupUntil = 0;
  sensorLastRetry = millis();

  setSensorRuntimeFault(true);
}

// Periodically retries sensor initialization until the hardware becomes available again.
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

// Converts raw gas resistance into a coarse human-readable air-quality label.
const char* getAirQualityLabel(float gasResistance) {
  float kOhm = gasResistance / 1000.0f;

  if (kOhm < 50.0f) {
    return "Poor";
  }

  if (kOhm < 100.0f) {
    return "Modest";
  }

  if (kOhm < 150.0f) {
    return "Normal";
  }

  if (kOhm < 200.0f) {
    return "Good";
  }
  
  return "Great";
}

// Formats the air-quality line for the LCD, including a helpful unit display.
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

// Performs one sensor read and updates the cached measurement values.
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

// Maps internal warning objects to short user-facing display messages.
void getWarningDisplayText(const Warning &w, char *dst, size_t dstSize) {
  if (dstSize == 0) return;

  switch (w.type) {
    case WARNING_TEMP_HIGH1: copyText(dst, dstSize, "Temperature a bit too high"); break;
    case WARNING_TEMP_HIGH2: copyText(dst, dstSize, "Temperature too high"); break;
    case WARNING_TEMP_HIGH3: copyText(dst, dstSize, "Temperature way too high"); break;
    case WARNING_TEMP_LOW1: copyText(dst, dstSize, "Temperature a bit too low"); break;
    case WARNING_TEMP_LOW2: copyText(dst, dstSize, "Temperature too low"); break;
    case WARNING_TEMP_LOW3: copyText(dst, dstSize, "Temperature way too low"); break;
    case WARNING_HUM_HIGH1:  copyText(dst, dstSize, "Humidity a bit too high"); break;
    case WARNING_HUM_HIGH2:  copyText(dst, dstSize, "Humidity too high"); break;
    case WARNING_HUM_HIGH3:  copyText(dst, dstSize, "Humidity way too high"); break;
    case WARNING_HUM_LOW1:  copyText(dst, dstSize, "Humidity a bit too low"); break;
    case WARNING_HUM_LOW2:  copyText(dst, dstSize, "Humidity too low"); break;
    case WARNING_HUM_LOW3:  copyText(dst, dstSize, "Humidity way too low"); break;
    case WARNING_AIR_OFF1:  copyText(dst, dstSize, "Airquality not the best"); break;
    case WARNING_AIR_OFF2:  copyText(dst, dstSize, "Bad Airquality"); break;
    case WARNING_AIR_OFF3:  copyText(dst, dstSize, "Very Bad Airquality"); break;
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

// Maps internal error objects to short user-facing display messages.
void getErrorDisplayText(const SystemError &e, char *dst, size_t dstSize) {
  if (dstSize == 0) return;

  switch (e.type) {
    case ERROR_SENSOR_INIT:    copyText(dst, dstSize, " No Sensor available"); break;
    case ERROR_SENSOR_RUNTIME: copyText(dst, dstSize, " Sensor disconnected"); break;
    case ERROR_BLE_INIT:       copyText(dst, dstSize, " Initial BLE connection missing. Waiting for connection..."); break;
    case ERROR_BLE_DISCONNECT: copyText(dst, dstSize, " BLE device disconnected. Reconnecting..."); break;
    default:                   copyText(dst, dstSize, "Unexpected error"); break;
  }
}

// Maps warning types to LED colors and blink behavior.
LedSpec getLedSpecForWarning(const Warning &w) {
  switch (w.type) {
    case WARNING_TEMP_HIGH1:
    case WARNING_TEMP_HIGH2:
    case WARNING_TEMP_HIGH3:
    case WARNING_TEMP_LOW1:
    case WARNING_TEMP_LOW2:
    case WARNING_TEMP_LOW3:
      return {255, 150, 0, true}; // Orange

    case WARNING_HUM_HIGH1:
    case WARNING_HUM_HIGH2:
    case WARNING_HUM_HIGH3:
    case WARNING_HUM_LOW1:
    case WARNING_HUM_LOW2:
    case WARNING_HUM_LOW3:
      return {255, 255, 0, true}; // Yellow

    case WARNING_AIR_OFF1:
    case WARNING_AIR_OFF2:
    case WARNING_AIR_OFF3:
      return {255, 0, 0, true}; // Red

    case WARNING_WEB_DISC:
      return {0, 0, 255, true}; // Blue

    case WARNING_TEST:
      return {0, 255, 0, false}; // Green

    default:
      return {255, 255, 255, true}; // White
  }
}

// Hints use a simple LED scheme because they are informational rather than critical.
LedSpec getLedSpecForHint(const Hint &h) {
  switch (h.type) {
    case WARNING_MSG:      return {255, 255, 255, false};  // White
    case WARNING_UNKNOWN:  return {255, 255, 255, true};   // White blink
    default:               return {255, 255, 255, true};   // White
  }
}

// Maps technical errors to a distinct LED pattern.
LedSpec getLedSpecForError(const SystemError &e) {
  switch (e.type) {
    case ERROR_SENSOR_INIT:    return {255, 0, 0, true};     // Red
    case ERROR_SENSOR_RUNTIME: return {255, 0, 0, true};     // Red
    case ERROR_BLE_INIT:       return {0, 0, 255, true};     // Blue
    case ERROR_BLE_DISCONNECT: return {0, 0, 255, true};     // Blue
    default:                   return {255, 255, 255, true}; // White
  }
}

// Composes both LCD lines based on the current UI state and the active content.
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
          snprintf(hintText, sizeof(hintText), " Hint: %s", h.message[0] ? h.message : "UNKNOWN");
        } else {
          snprintf(hintText, sizeof(hintText), " Message received: %s", h.message[0] ? h.message : "UNKNOWN");
        }
        copyText(line2, DISPLAY_SCROLL_TEXT_LEN + 1, hintText);
        return;
      }
    }

    makeDisplayLine(line1, "Warning");
    copyText(line2, DISPLAY_SCROLL_TEXT_LEN + 1, "No current warning");
    return;
  }

  if (currentMode == MODE_ERROR) {
    if (errorCount <= 0) {
      makeDisplayLine(line1, "Error");
      copyText(line2, DISPLAY_SCROLL_TEXT_LEN + 1, "No current error");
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

// Redraws the LCD only when content changes or the scroll position advances.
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

// Mirrors the current warning/error state on the RGB LED.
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

// Called when BLE connection is established.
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

// Called when the BLE connection drops.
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

// Processes a command received from the BLE device.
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

// Advances the currently visible page depending on the active mode.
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

// Switches to the next top-level display mode.
void handleModeButton() {
  enterMode(nextMode(currentMode));
  updateDisplay();
  updateLED();
}

// Acknowledges a local hint; actual warnings remain visible until cleared remotely.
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

// Initializes hardware, sensor state, BLE service, and the initial UI.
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

// Main event loop: service BLE, recover sensors, handle input, and refresh outputs.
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