import React, { useState } from "react";

interface Room {
    id: number;
    name: string;
}

interface ThresholdConfigViewProps {
    rooms: Room[];
}

const ThresholdConfigView: React.FC<ThresholdConfigViewProps> = ({ rooms }) => {
    const [selectedRoom, setSelectedRoom] = useState(rooms[0]);

    return (
        <div style={{ flex: 1, padding: 30, background: "#020817", color: "#fff" }}>
            <h1>Grenzwertkonfiguration</h1>

            <div style={{ marginTop: 20 }}>
                <label>Raum auswählen:</label>
                <select
                    value={selectedRoom.id}
                    onChange={(e) =>
                        setSelectedRoom(
                            rooms.find((r) => r.id === Number(e.target.value))!
                        )
                    }
                    style={{
                        marginLeft: 12,
                        padding: 8,
                        borderRadius: 8
                    }}
                >
                    {rooms.map((room) => (
                        <option key={room.id} value={room.id}>
                            {room.name}
                        </option>
                    ))}
                </select>
            </div>

            <div
                style={{
                    marginTop: 30,
                    background: "#0f172a",
                    padding: 24,
                    borderRadius: 12,
                    maxWidth: 500
                }}
            >
                <h3>{selectedRoom.name}</h3>

                <div style={{ marginTop: 20 }}>
                    <p>🌡️ Temperatur: 20°C – 26°C</p>
                    <p>💧 Luftfeuchte: 40% – 70%</p>
                    <p>🌬️ CO₂: max. 800 ppm</p>
                </div>

                <button
                    style={{
                        marginTop: 20,
                        padding: "10px 16px",
                        border: "none",
                        borderRadius: 8,
                        background: "#3b82f6",
                        color: "#fff",
                        cursor: "pointer"
                    }}
                >
                    Grenzwerte speichern
                </button>
            </div>
        </div>
    );
};

export default ThresholdConfigView;