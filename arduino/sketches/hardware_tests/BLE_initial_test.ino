#include <Arduino.h>
#include <ArduinoBLE.h>

// ===== BLE Setup =====
BLEService ledService("1234");  // eigener Service

// Characteristic zum Empfangen von Daten (WRITE vom Client)
BLEByteCharacteristic ledControlChar("5678", BLERead | BLEWrite);

// ===== LED Setup =====
const int ledPin = LED_BUILTIN;
bool shouldBlink = false;
unsigned long lastBlinkTime = 0;
const unsigned long blinkInterval = 500;
bool ledState = false;

// ===== Event Handler =====
void blePeripheralConnectHandler(BLEDevice central) {
  Serial.print("Verbunden mit: ");
  Serial.println(central.address());
}

void blePeripheralDisconnectHandler(BLEDevice central) {
  Serial.print("Getrennt von: ");
  Serial.println(central.address());
  shouldBlink = false;
  digitalWrite(ledPin, LOW);
}

// Wird aufgerufen, wenn Client Daten schreibt
void ledWritten(BLEDevice central, BLECharacteristic characteristic) {
  byte value = ledControlChar.value();

  Serial.print("Empfangen: ");
  Serial.println(value);

  if (value == 1) {
    shouldBlink = true;
  } else {
    shouldBlink = false;
    digitalWrite(ledPin, LOW);
  }
}

// ===== Setup =====
void setup() {
  Serial.begin(9600);
  while (!Serial);

  pinMode(ledPin, OUTPUT);

  if (!BLE.begin()) {
    Serial.println("BLE Start fehlgeschlagen!");
    while (1);
  }

  // Event Handler
  BLE.setEventHandler(BLEConnected, blePeripheralConnectHandler);
  BLE.setEventHandler(BLEDisconnected, blePeripheralDisconnectHandler);

  // BLE Name
  BLE.setLocalName("NanoLED");
  BLE.setDeviceName("NanoLED");

  // Service + Characteristic
  ledControlChar.setEventHandler(BLEWritten, ledWritten);
  ledControlChar.writeValue(0);

  ledService.addCharacteristic(ledControlChar);
  BLE.addService(ledService);

  BLE.setAdvertisedService(ledService);

  BLE.advertise();

  Serial.println("BLE bereit, warte auf Verbindung...");
}

// ===== Loop =====
void loop() {
  BLE.poll();

  // LED blinken, wenn aktiviert
  if (shouldBlink) {
    unsigned long currentTime = millis();

    if (currentTime - lastBlinkTime >= blinkInterval) {
      lastBlinkTime = currentTime;

      ledState = !ledState;
      digitalWrite(ledPin, ledState);
    }
  }
}