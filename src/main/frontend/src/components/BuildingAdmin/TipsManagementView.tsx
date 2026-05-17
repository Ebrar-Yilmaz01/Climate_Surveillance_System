import React, { useState } from "react";

const TipsManagementView: React.FC = () => {
    const [tips, setTips] = useState([
        "Fenster öffnen bei CO₂ > 800 ppm",
        "Luftbefeuchter prüfen bei Luftfeuchte < 40%",
        "Jalousien schließen bei Temperatur > 26°C"
    ]);

    const [newTip, setNewTip] = useState("");

    const addTip = () => {
        if (!newTip.trim()) return;
        setTips([...tips, newTip]);
        setNewTip("");
    };

    const deleteTip = (index: number) => {
        setTips(tips.filter((_, i) => i !== index));
    };

    return (
        <div style={{ flex: 1, padding: 30, background: "#020817", color: "#fff" }}>
    <h1>Tipp Management</h1>

    <div style={{ display: "flex", gap: 10, marginTop: 20 }}>
    <input
        value={newTip}
    onChange={(e) => setNewTip(e.target.value)}
    placeholder="Neuen Tipp eingeben..."
    style={{
        flex: 1,
            padding: 12,
            borderRadius: 8,
            border: "1px solid #334155",
            background: "#0f172a",
            color: "#fff"
    }}
    />

    <button
    onClick={addTip}
    style={{
        padding: "12px 18px",
            border: "none",
            borderRadius: 8,
            background: "#22c55e",
            color: "#fff",
            cursor: "pointer"
    }}
>
    Hinzufügen
    </button>
    </div>

    <div style={{ marginTop: 30 }}>
    {tips.map((tip, index) => (
        <div
            key={index}
        style={{
        display: "flex",
            justifyContent: "space-between",
            alignItems: "center",
            background: "#0f172a",
            padding: 14,
            borderRadius: 10,
            marginBottom: 12
    }}
    >
        <span>💡 {tip}</span>

    <button
        onClick={() => deleteTip(index)}
        style={{
        background: "none",
            border: "none",
            color: "#ef4444",
            cursor: "pointer"
    }}
    >
    ✕
                        </button>
                        </div>
    ))}
    </div>
    </div>
);
};

export default TipsManagementView;