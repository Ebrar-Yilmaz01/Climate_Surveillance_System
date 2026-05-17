import React from "react";

interface Room {
    id: number;
    name: string;
    temperature: number;
    humidity: number;
    airQuality: number;
}

interface RoomDataViewProps {
    rooms: Room[];
}

const statusColor = (ppm: number) => {
    if (ppm < 600) return "#22c55e";
    if (ppm < 800) return "#f59e0b";
    return "#ef4444";
};

const RoomDataView: React.FC<RoomDataViewProps> = ({ rooms }) => {
    return (
        <div style={{ flex: 1, padding: 30, background: "#020817", color: "#fff" }}>
    <h1>Raumbezogene Messdaten</h1>

    <div
    style={{
        display: "grid",
            gridTemplateColumns: "repeat(auto-fill, minmax(280px, 1fr))",
            gap: 20,
            marginTop: 30
    }}
>
    {rooms.map((room) => (
        <div
            key={room.id}
        style={{
        background: "#0f172a",
            borderRadius: 12,
            padding: 20,
            borderLeft: `4px solid ${statusColor(room.airQuality)}`
    }}
    >
        <h3>{room.name}</h3>

        <div style={{ marginTop: 14, lineHeight: 1.9 }}>
        <div>🌡️ Temperatur: {room.temperature}°C</div>
    <div>💧 Luftfeuchte: {room.humidity}%</div>
    <div style={{ color: statusColor(room.airQuality) }}>
    🌬️ CO₂: {room.airQuality} ppm
    </div>
    </div>

    <div
        style={{
        marginTop: 14,
            padding: 10,
            borderRadius: 8,
            background: "#1e293b",
            fontSize: 13,
            color: "#94a3b8"
    }}
    >
        Historie & Alerts verfügbar
    </div>
    </div>
    ))}
    </div>
    </div>
);
};

export default RoomDataView;