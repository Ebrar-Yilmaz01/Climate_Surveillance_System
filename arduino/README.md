# ClimateCanary – Arduino Sensor Station

This folder contains the Arduino firmware for the room-climate sensor station used in the ClimateCanary project.

## Purpose

The sensor station measures room climate data and communicates over BLE. It also provides local feedback via:

- RGB LED
- LCD display
- buttons for mode switching, warning browsing, and hint acknowledgement

## Main features

- Periodic measurements of:
  - Temperature
  - Humidity
  - Air quality (derived from gas resistance for LCD output)
- BLE peripheral mode
- BLE data transmission and command / message reception
- Warning handling with multiple entries 
- Hint / message handling with acknowledgement button
- Error handling for:
  - Sensor failure
  - BLE initial failure
  - BLE disconnect during runtime
- Local display modes:
  - Normal (measurements)
  - Warnings (+ Hints)
  - Errors
- LED colouring to corresponding warning / error
- Non-blocking UI logic
- Measurement buffer for BLE resend after reconnect
- Sensor recovery after disconnect
- Scrollable LCD line 2 for longer texts

## Button behavior

- BTN_NEXT:
  - Iterates within the currently active mode
  - Normal mode: cycles through measurement pages
  - Warning mode: cycles through warnings and hints
  - Error mode: cycles through errors

- BTN_MODE:
  - cycles through the main modes
  - normal -> warning -> error -> normal -> ...

- BTN_ACK:
  - accepts and removes hint / message entries
  - briefly shows an acknowledgement message

## BLE commands

Supported commands depend on the BLE device side, but the firmware recognizes all predefined messages documented in the lookup-table for warning and errors.

## Display behavior

The LCD shows:

- Normal mode:
  - temperature
  - humidity
  - air quality
- Warning mode:
  - warnings remain numbered
  - hints appear after warnings and are also numbered
- Error mode:
  - error entries are numbered

Long line 2 texts scroll horizontally without blocking the rest of the system.

## Files

- `current_working_sketch.ino` – main Arduino sketch
- `README.md` – project overview
- `INSTALLATION.md` – setup and flashing instructions
- `Raspberry_arduino_Message_lookup_table.xlsx` - warning, hint, messages and error lookup table for LCD and LED configuration
- `Manual_test_matrix.xlsx` - documentation of overview of manual tests

## Notes

- The sketch is designed for Arduino IDE.
- The implementation uses non-blocking timing via `millis()`.
- Hardware-specific pin mappings can be adjusted in the configuration section of the sketch.