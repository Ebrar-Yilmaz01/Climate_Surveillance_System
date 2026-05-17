import React, { useState } from "react";

const UserManagementView: React.FC = () => {
    const [users, setUsers] = useState([
        { id: 1, name: "Max Mustermann", role: "Employee", room: "Büro 1.01" },
        { id: 2, name: "Anna Leitung", role: "Manager", room: "Büro 2.03" },
        { id: 3, name: "Admin User", role: "Systemadmin", room: "-" }
    ]);

    const deleteUser = (id: number) => {
        setUsers(users.filter((u) => u.id !== id));
    };

    return (
        <div style={{ flex: 1, padding: 30, background: "#020817", color: "#fff" }}>
            <h1>Userverwaltung</h1>

            <div style={{ marginTop: 24 }}>
                {users.map((user) => (
                    <div
                        key={user.id}
                        style={{
                            display: "grid",
                            gridTemplateColumns: "2fr 1fr 1fr auto",
                            gap: 12,
                            padding: 16,
                            background: "#0f172a",
                            borderRadius: 10,
                            marginBottom: 12,
                            alignItems: "center"
                        }}
                    >
                        <span>{user.name}</span>
                        <span>{user.role}</span>
                        <span>{user.room}</span>

                        <button
                            onClick={() => deleteUser(user.id)}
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

            <button
                style={{
                    marginTop: 20,
                    padding: "12px 18px",
                    borderRadius: 8,
                    border: "none",
                    background: "#22c55e",
                    color: "#fff",
                    cursor: "pointer"
                }}
            >
                + Nutzer hinzufügen
            </button>
        </div>
    );
};

export default UserManagementView;