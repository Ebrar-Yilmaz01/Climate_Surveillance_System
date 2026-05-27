import React from "react";

type View = "rooms" | "thresholds" | "tips";

interface BuildingSidebarProps {
    view: View;
    onSelect: (view: View) => void;
}

const BuildingSidebar: React.FC<BuildingSidebarProps> = ({ view, onSelect }) => {
    const menuItems: { key: View; label: string; icon: string }[] = [
        { key: "rooms", label: "Room data", icon: "🏢" },
        { key: "thresholds", label: "Thresholds", icon: "⚙️" },
        { key: "tips", label: "Tipps", icon: "💡" }
    ];

    return (
        <div
            style={{
                width: 250,
                background: "#0f172a",
                padding: 24,
                color: "#fff",
                borderRight: "1px solid #1e293b"
            }}
        >
            <h2 style={{ fontSize: 18, marginBottom: 24 }}>Building Admin </h2>

            {menuItems.map((item) => (
                <button
                    key={item.key}
                    onClick={() => onSelect(item.key)}
                    style={{
                        width: "100%",
                        display: "flex",
                        alignItems: "center",
                        gap: 12,
                        padding: "12px 14px",
                        marginBottom: 10,
                        borderRadius: 10,
                        border: "none",
                        cursor: "pointer",
                        background: view === item.key ? "#1e293b" : "transparent",
                        color: view === item.key ? "#fff" : "#94a3b8",
                        fontSize: 15,
                        textAlign: "left"
                    }}
                >
                    <span>{item.icon}</span>
                    {item.label}
                </button>
            ))}
        </div>
    );
};

export default BuildingSidebar;