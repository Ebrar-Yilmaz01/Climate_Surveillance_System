#include <Wire.h>
#include <Adafruit_Sensor.h>
#include <Adafruit_BME680.h>
#include "rgb_lcd.h"

// -------- Pins --------
#define BTN_TEMP 2
#define BTN_HUM  3
#define BTN_PRES 4

#define RED   A0
#define GREEN A1
#define BLUE  A2

// -------- Objekte --------
Adafruit_BME680 bme;
rgb_lcd lcd;

// -------- State --------
int mode = 0;

// -------- Setup --------
void setup() {
  Serial.begin(9600);

  // Buttons
  pinMode(BTN_TEMP, INPUT_PULLUP);
  pinMode(BTN_HUM, INPUT_PULLUP);
  pinMode(BTN_PRES, INPUT_PULLUP);

  // LED
  pinMode(RED, OUTPUT);
  pinMode(GREEN, OUTPUT);
  pinMode(BLUE, OUTPUT);

  // LCD
  lcd.begin(16, 2);
  lcd.print("Starting...");
  
  // Sensor
  if (!bme.begin()) {
    lcd.clear();
    lcd.print("Sensor ERROR!");
    while (1);
  }

  // Sensor Config
  bme.setTemperatureOversampling(BME680_OS_8X);
  bme.setHumidityOversampling(BME680_OS_2X);
  bme.setPressureOversampling(BME680_OS_4X);
  bme.setIIRFilterSize(BME680_FILTER_SIZE_3);
  bme.setGasHeater(320, 150);

  delay(1000);
  lcd.clear();
}

// -------- LED Steuerung --------
void setColor(int r, int g, int b) {
  analogWrite(RED, r);
  analogWrite(GREEN, g);
  analogWrite(BLUE, b);
}

// -------- Loop --------
void loop() {

  // -------- Button Handling --------
  if (!digitalRead(BTN_TEMP)) {
    mode = 0;
    delay(200); // Entprellen
    lcd.clear();
  }

  if (!digitalRead(BTN_HUM)) {
    mode = 1;
    delay(200);
    lcd.clear();
  }

  if (!digitalRead(BTN_PRES)) {
    mode = 2;
    delay(200);
    lcd.clear();
  }

  // -------- Sensor lesen --------
  if (!bme.performReading()) {
    lcd.setCursor(0, 0);
    lcd.print("Read Error");
    return;
  }

  // -------- Anzeige + LED --------
  lcd.setCursor(0, 0);

  if (mode == 0) {
    // Temperatur
    setColor(255, 0, 0); // rot

    lcd.print("Temp:");
    lcd.setCursor(0, 1);
    lcd.print(bme.temperature);
    lcd.print(" C     ");
  }

  else if (mode == 1) {
    // Feuchtigkeit
    setColor(0, 255, 0); // gruen

    lcd.print("Humidity:");
    lcd.setCursor(0, 1);
    lcd.print(bme.humidity);
    lcd.print(" %     ");
  }

  else if (mode == 2) {
    // Druck
    setColor(0, 0, 255); // blau

    lcd.print("Pressure:");
    lcd.setCursor(0, 1);
    lcd.print(bme.pressure / 100.0);
    lcd.print(" hPa   ");
  }

  delay(500);
}