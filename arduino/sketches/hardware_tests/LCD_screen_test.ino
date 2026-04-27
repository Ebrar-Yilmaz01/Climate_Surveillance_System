#include <Wire.h>
#include <Adafruit_Sensor.h>
#include <Adafruit_BME680.h>

Adafruit_BME680 bme;

void setup() {
  Serial.begin(9600);

  if (!bme.begin()) {
    Serial.println("Sensor nicht gefunden!");
    while (1);
  }
}

void loop() {
  if (!bme.performReading()) {
    Serial.println("Fehler beim Lesen");
    return;
  }

  Serial.print("Temp: ");
  Serial.print(bme.temperature);
  Serial.println(" °C");

  Serial.print("Humidity: ");
  Serial.print(bme.humidity);
  Serial.println(" %");

  Serial.print("Pressure: ");
  Serial.print(bme.pressure / 100.0);
  Serial.println(" hPa");

  Serial.println("----------------");
  delay(2000);
}