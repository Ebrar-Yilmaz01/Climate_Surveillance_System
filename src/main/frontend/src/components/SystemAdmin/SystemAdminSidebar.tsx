import React from "react";

type View = "users" | "buildings" | "devices";

interface SystemAdminSidebarProps {
    view: View;
    onSelect: (view: View) => void;
}

const SystemAdminSidebar: React.FC<SystemAdminSidebarProps> = ({
                                                                   view,
                                                                   onSelect
                                                               }) => {
    const items: { key: View; label: string; icon: string }[] = [
        { key: "users", label: "User Management", icon: "👤" },
        { key: "buildings", label: "Building Structure", icon: "🏢" },
        { key: "devices", label: "Device Management", icon: "🖥️" }
    ];

    return (
        <div
            style={{
                width: 260,
                background: "#0f172a",
                padding: 24,
                color: "#fff",
                borderRight: "1px solid #1e293b"
            }}
        >
            <h2 style={{ marginBottom: 24 }}>Systemadmin</h2>

            {items.map((item) => (
                <button
                    key={item.key}
                    onClick={() => onSelect(item.key)}
                    style={{
                        width: "100%",
                        display: "flex",
                        alignItems: "center",
                        gap: 12,
                        padding: "12px 14px",
                        marginBottom: 12,
                        border: "none",
                        borderRadius: 10,
                        cursor: "pointer",
                        background: view === item.key ? "#1e293b" : "transparent",
                        color: view === item.key ? "#fff" : "#94a3b8",
                        textAlign: "left",
                        fontSize: 15
                    }}
                >
                    <span>{item.icon}</span>
                    {item.label}
                </button>
            ))}
        </div>
    );
};

export default SystemAdminSidebar;