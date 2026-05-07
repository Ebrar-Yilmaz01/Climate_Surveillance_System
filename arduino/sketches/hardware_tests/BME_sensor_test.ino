#include "rgb_lcd.h"
#include <Adafruit_BME680.h>

#define BTN1 2

rgb_lcd lcd;
Adafruit_BME680 bme;

int mode = 0;

void setup() {
  pinMode(BTN1, INPUT_PULLUP);

  lcd.begin(16, 2);
  bme.begin();
}

void loop() {
  if (!digitalRead(BTN1)) {
    mode = (mode + 1) % 2;
    delay(300);
    lcd.clear();
  }

  bme.performReading();

  if (mode == 0) {
    lcd.setCursor(0, 0);
    lcd.print("Temp:");
    lcd.print(bme.temperature);
  } else {
    lcd.setCursor(0, 0);
    lcd.print("Hum:");
    lcd.print(bme.humidity);
  }

  delay(500);
}