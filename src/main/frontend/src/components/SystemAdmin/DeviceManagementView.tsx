import React, { useState } from "react";

const DeviceManagementView: React.FC = () => {
    const [devices] = useState([
        {
            raspberryId: "RPI-001",
            sensorStation: "SEN-101",
            room: "Büro 1.01"
        },
        {
            raspberryId: "RPI-002",
            sensorStation: "SEN-102",
            room: "Konferenz 2.A"
        },
        {
            raspberryId: "RPI-003",
            sensorStation: "SEN-103",
            room: "Kantine"
        }
    ]);

    return (
        <div style={{ flex: 1, padding: 30, background: "#020817", color: "#fff" }}>
            <h1>Gerätemanagement</h1>

            <div style={{ marginTop: 24 }}>
                {devices.map((device, index) => (
                    <div
                        key={index}
                        style={{
                            display: "grid",
                            gridTemplateColumns: "1fr 1fr 1fr",
                            gap: 12,
                            padding: 16,
                            background: "#0f172a",
                            borderRadius: 10,
                            marginBottom: 12
                        }}
                    >
                        <span>🖥️ {device.raspberryId}</span>
                        <span>📡 {device.sensorStation}</span>
                        <span>📍 {device.room}</span>
                    </div>
                ))}
            </div>

            <div style={{ display: "flex", gap: 12, marginTop: 20 }}>
                <button
                    style={{
                        padding: "12px 18px",
                        border: "none",
                        borderRadius: 8,
                        background: "#22c55e",
                        color: "#fff",
                        cursor: "pointer"
                    }}
                >
                    + Raspberry Pi anlegen
                </button>

                <button
                    style={{
                        padding: "12px 18px",
                        border: "none",
                        borderRadius: 8,
                        background: "#3b82f6",
                        color: "#fff",
                        cursor: "pointer"
                    }}
                >
                    + Sensorstation anlegen
                </button>
            </div>
        </div>
    );
};

export default DeviceManagementView;