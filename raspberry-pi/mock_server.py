from fastapi import FastAPI
app = FastAPI()

@app.post("/api/raspberry/sensor-data")
async def sensor_data(body: dict):
    print(f"📡 {len(body['measurements'])} Messwerte erhalten!")
    return {"accepted": True}

@app.get("/raspberry-api/thresholds")
async def thresholds():
    return {
        "room_id": "test",
        "temperature_max": 25.0,
        "humidity_max": 60.0,
        "air_quality_max": 1000
    }

@app.post("/api/raspberry/heartbeat")
async def heartbeat(body: dict):
    print(f"❤️ Heartbeat von {body['raspberry_id']}")
    return {"status": "ok"}
