import React, { useState } from "react";

const BuildingStructureView: React.FC = () => {
    const [buildings] = useState([
        {
            building: "Gebäude A",
            departments: ["IT", "HR", "Sales"]
        },
        {
            building: "Gebäude B",
            departments: ["Finance", "Support"]
        }
    ]);

    return (
        <div style={{ flex: 1, padding: 30, background: "#020817", color: "#fff" }}>
            <h1>Gebäudestruktur</h1>

            <div style={{ marginTop: 24 }}>
                {buildings.map((b, index) => (
                    <div
                        key={index}
                        style={{
                            background: "#0f172a",
                            padding: 20,
                            borderRadius: 12,
                            marginBottom: 16
                        }}
                    >
                        <h3>{b.building}</h3>

                        <div style={{ marginTop: 12 }}>
                            {b.departments.map((dep, i) => (
                                <div
                                    key={i}
                                    style={{
                                        padding: "8px 12px",
                                        marginTop: 8,
                                        background: "#1e293b",
                                        borderRadius: 8
                                    }}
                                >
                                    🏢 {dep}
                                </div>
                            ))}
                        </div>
                    </div>
                ))}
            </div>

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
                + Gebäude / Abteilung hinzufügen
            </button>
        </div>
    );
};

export default BuildingStructureView;