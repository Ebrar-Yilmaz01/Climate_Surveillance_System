#include <ArduinoBLE.h>
#include <Wire.h>
#include <Adafruit_Sensor.h>
#include <Adafruit_BME680.h>
#include "rgb_lcd.h"
#include <string.h>

// -------------------- CONFIG --------------------
#define STATION_ID "ClimateStation"

#define MEASURE_INTERVAL 30000UL
#define DATA_CHAR_SIZE 60
#define CMD_CHAR_SIZE 40

#define AIR_THRESHOLD 2000000.0f

#define BTN_NEXT 2
#define BTN_MODE 3
#define BTN_DEBUG 4

#define RED   A0
#define GREEN A1
#define BLUE  A2

// -------------------- OBJECTS --------------------
Adafruit_BME680 bme;
rgb_lcd lcd;

// -------------------- STATES --------------------
enum DisplayMode { MODE_REGULAR, MODE_WARNING, MODE_ERROR };
DisplayMode currentMode = MODE_REGULAR;

bool debugMode = false;
bool bleConnected = false;
bool sensorFault = false;

bool warningLatched = false;
bool userOverride = false;

int displayIndex = 0;

// -------------------- DATA --------------------
struct Measurement {
  float temp;
  float hum;
  float air;
};

Measurement lastMeasurement = {0.0f, 0.0f, 0.0f};

// -------------------- BLE --------------------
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

// -------------------- TIMING --------------------
unsigned long lastMeasurementTime = 0;
unsigned long lastDebugUpdate = 0;
unsigned long lastNextPressTime = 0;
unsigned long lastModePressTime = 0;
unsigned long lastDebugPressTime = 0;

// -------------------- BLINK --------------------
unsigned long lastBlink = 0;
bool ledState = false;

// -------------------- EXTERNAL MESSAGE --------------------
char externalMessage[17] = "";
bool hasExternalMessage = false;

// -------------------- HELPERS --------------------
void setLED(int r, int g, int b) {
  analogWrite(RED, r);
  analogWrite(GREEN, g);
  analogWrite(BLUE, b);
}

bool buttonPressed(uint8_t pin, unsigned long &lastPressTime, unsigned long debounceMs = 200UL) {
  if (digitalRead(pin) == LOW && (millis() - lastPressTime) > debounceMs) {
    lastPressTime = millis();
    return true;
  }
  return false;
}

bool isAirWarning() {
  return lastMeasurement.air >= AIR_THRESHOLD;
}

void syncWarningState(bool warningNow) {
  if (warningNow) {
    if (!warningLatched) {
      lastBlink = millis();
      ledState = true;
    }
    warningLatched = true;
    userOverride = false;
  } else {
    warningLatched = false;
    userOverride = false;
    lastBlink = 0;
    ledState = false;
  }
}

// -------------------- SENSOR --------------------
bool readSensor(Measurement &m) {
  if (!bme.performReading()) {
    return false;
  }

  m.temp = bme.temperature;
  m.hum = bme.humidity;
  m.air = bme.gas_resistance;

  return true;
}

// -------------------- PAYLOAD --------------------
void createPayload(char *out, size_t outSize, const Measurement &m) {
  snprintf(out, outSize, "%s|%.1f,%.1f,%.0f",
           STATION_ID, m.temp, m.hum, m.air);
}

// -------------------- LED UPDATE --------------------
void updateLED() {
  if (sensorFault || currentMode == MODE_ERROR) {
    setLED(255, 0, 0);
    return;
  }

  if (warningLatched) {
    if (millis() - lastBlink >= 500UL) {
      lastBlink = millis();
      ledState = !ledState;
    }

    if (ledState) setLED(255, 150, 0);
    else setLED(0, 0, 0);
    return;
  }

  if (lastMeasurement.air < AIR_THRESHOLD) {
    setLED(0, 255, 0);
  } else if (lastMeasurement.air < AIR_THRESHOLD * 1.5f) {
    setLED(255, 150, 0);
  } else {
    setLED(255, 0, 0);
  }
}

// -------------------- DISPLAY --------------------
void updateDisplay() {

  lcd.clear();

  // ---------------- ERROR PRIORITY ----------------
  if (sensorFault) {
    lcd.print("Sensor Error");
    lcd.setCursor(0,1);
    lcd.print("Check Sensor");
    return;
  }

  if (!bleConnected) {
    lcd.print("BLE Disconn.");
    lcd.setCursor(0,1);
    lcd.print("Waiting...");
    return;
  }

  if (currentMode == MODE_ERROR) {
    lcd.print("Manual Error");
    lcd.setCursor(0,1);
    lcd.print("From Backend");
    return;
  }

  // ---------------- EXTERNAL MESSAGE ----------------
  if (hasExternalMessage) {
    lcd.print("MESSAGE:");
    lcd.setCursor(0,1);
    lcd.print(externalMessage);
    return;
  }

  // ---------------- DEBUG ----------------
  if (debugMode) {
    lcd.print("DEBUG");
    lcd.setCursor(0,1);
    lcd.print(bleConnected ? "BLE OK" : "NO BLE");
    return;
  }

  // ---------------- MODES ----------------
  if (currentMode == MODE_REGULAR) {

    if (displayIndex == 0) {
      lcd.print("Temp:");
      lcd.setCursor(0,1);
      lcd.print(lastMeasurement.temp,1);
      lcd.print(" C");
    }
    else if (displayIndex == 1) {
      lcd.print("Humidity:");
      lcd.setCursor(0,1);
      lcd.print(lastMeasurement.hum,1);
      lcd.print(" %");
    }
    else {
      lcd.print("Air:");
      lcd.setCursor(0,1);
      lcd.print(lastMeasurement.air,0);
    }

    return;
  }

  if (currentMode == MODE_WARNING) {

    if (!isAirWarning()) {
      lcd.print("No Warning");
      lcd.setCursor(0,1);
      lcd.print("All Good");
      return;
    }

    lcd.print("WARNING!");
    lcd.setCursor(0,1);
    lcd.print("Air Quality Bad");
    return;
  }
}

// -------------------- COMMAND --------------------
void handleCommand(char *cmd) {

  // Trim newline
  for (int i = 0; cmd[i]; i++) {
    if (cmd[i] == '\n' || cmd[i] == '\r') {
      cmd[i] = '\0';
      break;
    }
  }

  Serial.print("CMD: ");
  Serial.println(cmd);

  if (strcmp(cmd, "ERROR_ON") == 0) {
    currentMode = MODE_ERROR;
    hasExternalMessage = false;
  }
  else if (strcmp(cmd, "ERROR_OFF") == 0) {
    currentMode = MODE_REGULAR;
    hasExternalMessage = false;
  }
  else {
    // alles andere → anzeigen
    strncpy(externalMessage, cmd, 16);
    externalMessage[16] = '\0';
    hasExternalMessage = true;
  }

  updateDisplay();
}

// -------------------- BLE EVENTS --------------------
void onConnect(BLEDevice central) {
  bleConnected = true;
  Serial.print("Connected: ");
  Serial.println(central.address());
  updateDisplay();
}

void onDisconnect(BLEDevice central) {
  (void)central;
  bleConnected = false;
  Serial.println("Disconnected");
  updateDisplay();
}

// -------------------- SETUP --------------------
void setup() {
  Serial.begin(9600);

  pinMode(BTN_NEXT, INPUT_PULLUP);
  pinMode(BTN_MODE, INPUT_PULLUP);
  pinMode(BTN_DEBUG, INPUT_PULLUP);

  pinMode(RED, OUTPUT);
  pinMode(GREEN, OUTPUT);
  pinMode(BLUE, OUTPUT);

  setLED(0, 0, 0);

  lcd.begin(16, 2);
  lcd.clear();

  if (!bme.begin(0x77)) {
    lcd.print("Sensor Error");
    Serial.println("BME680 init failed");
    while (1) {
      delay(100);
    }
  }

  bme.setGasHeater(320, 150);

  if (!BLE.begin()) {
    lcd.clear();
    lcd.print("BLE Error");
    Serial.println("BLE.begin() failed");
    while (1) {
      delay(100);
    }
  }

  BLE.setLocalName(STATION_ID);
  BLE.setAdvertisedService(climateService);

  BLE.setEventHandler(BLEConnected, onConnect);
  BLE.setEventHandler(BLEDisconnected, onDisconnect);

  climateService.addCharacteristic(dataChar);
  climateService.addCharacteristic(commandChar);

  BLE.addService(climateService);
  BLE.advertise();

  lastMeasurementTime = millis() - MEASURE_INTERVAL;
  lastDebugUpdate = millis() - 1000UL;

  if (readSensor(lastMeasurement)) {
    sensorFault = false;
    syncWarningState(isAirWarning());
  } else {
    sensorFault = true;
  }

  updateLED();
  updateDisplay();

  lcd.clear();
  lcd.print("READY");
  Serial.println("READY");
}

// -------------------- LOOP --------------------
void loop() {
  BLE.poll();

  if (commandChar.written()) {
    char buf[CMD_CHAR_SIZE + 1];
    int len = commandChar.readValue((uint8_t*)buf, CMD_CHAR_SIZE);
    if (len > 0) {
      buf[len] = '\0';
      handleCommand(buf);
    }
  }

  if (buttonPressed(BTN_NEXT, lastNextPressTime)) {
    displayIndex = (displayIndex + 1) % 3;
    userOverride = true;
    updateDisplay();
  }

  if (buttonPressed(BTN_MODE, lastModePressTime)) {
    currentMode = (DisplayMode)((currentMode + 1) % 3);
    userOverride = true;
    updateDisplay();
  }

  if (buttonPressed(BTN_DEBUG, lastDebugPressTime)) {
    debugMode = !debugMode;
    userOverride = true;
    updateDisplay();
  }

  if (!debugMode && millis() - lastMeasurementTime >= MEASURE_INTERVAL) {
    if (readSensor(lastMeasurement)) {
      sensorFault = false;
      syncWarningState(isAirWarning());

      char payload[DATA_CHAR_SIZE];
      createPayload(payload, sizeof(payload), lastMeasurement);

      dataChar.writeValue(payload);
      Serial.println(payload);
    } else {
      sensorFault = true;
    }

    updateLED();
    updateDisplay();
    lastMeasurementTime = millis();
  }

  if (debugMode && millis() - lastDebugUpdate >= 1000UL) {
    if (readSensor(lastMeasurement)) {
      sensorFault = false;
      syncWarningState(isAirWarning());
    } else {
      sensorFault = true;
    }

    updateLED();
    updateDisplay();
    lastDebugUpdate = millis();
  }

  updateLED();
}