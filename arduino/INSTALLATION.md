# Installation Guide – Arduino Sensor Station

## 1. Requirements

### Software
- Arduino IDE
- Arduino Nano 33 BLE board package
- Required libraries:
  - `ArduinoBLE`
  - `Adafruit BME680`
  - `rgb_lcd`
  - `Wire`

### Hardware
- Arduino Nano 33 BLE
- BME680 / BME688 sensor
- RGB LED
- I2C LCD display
- 3 buttons
- Breadboard / wiring + resistors as needed

## 2. Wiring

Please check the corresponding circuit-plans in [g2t4/docs/arduino](https://git.uibk.ac.at/informatik/qe/swa_swe/swe/swess26/group2/g2t4/-/tree/6dd190b9c96456d82a92c678cc154e3bbeaf37b2/docs/Arduino).

## 3. Arduino IDE setup

1. Open Arduino IDE.
2. Install the required board support for the Nano 33 BLE if it is not already available.
3. Install the libraries listed above via the Library Manager.
4. Open the sketch file [current_working_sketch.ino](https://git.uibk.ac.at/informatik/qe/swa_swe/swe/swess26/group2/g2t4/-/blob/6dd190b9c96456d82a92c678cc154e3bbeaf37b2/arduino/sketches/current_working_sketch.ino).
5. Check the pin definitions and the `STATION_ID`.
6. Select the correct board and port.
7. Upload the sketch.

## 4. Runtime configuration

The following values are configured directly in the sketch:

- `STATION_ID`
- button pins
- LED pins
- measurement interval
- debounce interval
- blink interval
- scroll timing
- buffer size

If the hardware layout changes, update these constants in the configuration section of the sketch.

## 5. First start

After flashing the sketch:

1. Open the Serial Monitor if needed.
2. Verify that the LCD shows the expected startup state.
3. Check the RGB LED behavior.
4. Connect the BLE-device central.
5. Send a test command such as `TEST` or a test message if you want to test the connection.

## 6. Expected behavior

- The device measures temperature, humididty and gas resistance (displayed as `Airquality`) periodically.
- BLE communication is non-blocking.
- Warnings and hints are displayed in the warning mode.
- Errors are displayed in the error mode.
- Sensor disconnects trigger recovery attempts to minimize false measurements.
- BLE disconnects trigger the corresponding error state.
- Buffered measurement data is resent after BLE reconnect.

## 7. Troubleshooting

### Sensor does not read valid values
- Check the I2C wiring.
- Verify sensor power and connection.
- Reconnect the sensor and wait for recovery.

### BLE does not connect
- Check that the Arduino is powered and advertising.
- Verify the BLE-devices central logic.
- Ensure the `STATION_ID` is correct.

### LCD shows garbled or missing text
- Check the LCD wiring.
- Verify the I2C address if the display uses a different one.
- Confirm that the library version matches the hardware.

### Buttons do not react
- Check that each button uses `INPUT_PULLUP`.
- Verify wiring to GND.
- Confirm the correct pin assignment in the sketch.

### RGB LED shows wrong colour
- Check correct wiring.
- Confirm the correct pin assignment for each colour.
- Check colour code if pin assignment is mixed up.

#### In emergencies or fatal errors a total system reset might be of use. It can be achieved by runplugging and reconnecting the whole sensor station of it's power source.

## 8. Project notes

This firmware is intended for a university prototype and focuses on:

- clean state handling
- non-blocking behavior
- robust BLE and sensor recovery
- readable local feedback on the LCD and LED
