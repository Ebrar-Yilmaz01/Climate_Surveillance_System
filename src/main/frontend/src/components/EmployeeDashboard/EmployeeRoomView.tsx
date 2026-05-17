import React from "react";

type Room = {
    name: string;
    sensors: {
        temperature: number;
        humidity: number;
        airQuality: number;
    };
};

const getColor = (value: number, type: string) => {
    if (type === "temperature") return value > 26 ? "#f59e0b" : "#94a3b8";
    if (type === "humidity") return value > 70 ? "#f59e0b" : "#94a3b8";
    if (type === "airQuality") {
        if (value < 600) return "#22c55e";
        if (value < 800) return "#f59e0b";
        return "#ef4444";
    }
};

const Sensor = ({ label, value, unit, color }: any) => (
    <div style={{
    background: "#0f172a",
        padding: 20,
        borderRadius: 10,
        minWidth: 150,
        textAlign: "center"
}}>
<div style={{ fontSize: 12, color: "#64748b" }}>{label}</div>
<div style={{ fontSize: 24, fontWeight: 700, color }}>
{value} {unit}
</div>
</div>
);

const RoomView: React.FC<{ room: Room }> = ({ room }) => {
    return (
        <div style={{
        flex: 1,
            padding: 30,
            background: "#020817",
            color: "white"
    }}>
    <h1>{room.name}</h1>

    <div style={{ display: "flex", gap: 20, marginTop: 30 }}>
    <Sensor
        label="🌡️ Temperatur"
    value={room.sensors.temperature}
    unit="°C"
    color={getColor(room.sensors.temperature, "temperature")}
    />
    <Sensor
    label="💧 Luftfeuchtigkeit"
    value={room.sensors.humidity}
    unit="%"
    color={getColor(room.sensors.humidity, "humidity")}
    />
    <Sensor
    label="🌬️ CO₂"
    value={room.sensors.airQuality}
    unit="ppm"
    color={getColor(room.sensors.airQuality, "airQuality")}
    />
    </div>
    </div>
);
};

export default RoomView;