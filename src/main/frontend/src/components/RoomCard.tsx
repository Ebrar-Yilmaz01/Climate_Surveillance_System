import React from "react";

type RoomStatus = "ok" | "warning" | "critical";

interface Room {
    id: number;
    name: string;
    floor: number;
    capacity: number;
    sensors: {
        temperature: number;
        humidity: number;
        airQuality: number;
    };
    status: RoomStatus;
}

const STATUS_COLOR: Record<RoomStatus, string> = {
    ok: "#22c55e",
    warning: "#f59e0b",
    critical: "#ef4444",
};

function airQualityMeta(ppm: number) {
    if (ppm < 600) return { color: "#22c55e" };
    if (ppm < 800) return { color: "#f59e0b" };
    return { color: "#ef4444" };
}

const SensorBadge = ({ icon, value, unit, color }: any) => (
    <div style={{ textAlign: "center" }}>
        <div>{icon}</div>
        <div style={{ color }}>{value}{unit}</div>
    </div>
);

const RoomCard = ({ room }: { room: Room }) => {
    const sc = STATUS_COLOR[room.status];
    const aq = airQualityMeta(room.sensors.airQuality);

    return (
        <div style={{
            background: "#0f172a",
            border: `1px solid ${sc}`,
            borderRadius: 10,
            padding: 20,
            width: 260
        }}>
            <h3>{room.name}</h3>

            <div style={{ display: "flex", justifyContent: "space-between" }}>
                <SensorBadge icon="🌡️" value={room.sensors.temperature} unit="°C" color="#94a3b8" />
                <SensorBadge icon="💧" value={room.sensors.humidity} unit="%" color="#94a3b8" />
                <SensorBadge icon="🌬️" value={room.sensors.airQuality} unit="ppm" color={aq.color} />
            </div>
        </div>
    );
};

export default RoomCard;