#define BTN1 2
#define BTN2 3
#define BTN3 4

void setup() {
  Serial.begin(9600);

  pinMode(BTN1, INPUT_PULLUP);
  pinMode(BTN2, INPUT_PULLUP);
  pinMode(BTN3, INPUT_PULLUP);
}

void loop() {
  Serial.print("B1: "); Serial.print(!digitalRead(BTN1));
  Serial.print(" | B2: "); Serial.print(!digitalRead(BTN2));
  Serial.print(" | B3: "); Serial.println(!digitalRead(BTN3));

  delay(200);
}