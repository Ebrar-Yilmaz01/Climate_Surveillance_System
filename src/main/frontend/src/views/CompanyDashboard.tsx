import React from "react";
import NavbarComponent from "../components/NavbarComponent";
import { FooterComponent } from "../components/FooterComponent";

// MOCK DATA (Departments!)
const departments = [
    { name: "IT", alerts: 5, trend: "down", airQuality: 780 },
    { name: "HR", alerts: 2, trend: "stable", airQuality: 620 },
    { name: "Sales", alerts: 0, trend: "up", airQuality: 500 },
    { name: "Finance", alerts: 3, trend: "down", airQuality: 700 }
];

// COLORS
const trendColor: any = {
    up: "#22c55e",
    stable: "#f59e0b",
    down: "#ef4444"
};

const CompanyDashboard: React.FC = () => {

    const totalAlerts = departments.reduce((sum, d) => sum + d.alerts, 0);
    const critical = departments.filter(d => d.alerts > 3).length;

    return (
        <div style={{ padding: 30, background: "#020817", minHeight: "100vh", color: "#fff" }}>

            <NavbarComponent />

            <h1>Firmen Dashboard</h1>

            {/* ── KPI CARDS ── */}
            <div style={{ display: "flex", gap: 16, marginBottom: 30 }}>
                <div className="stat-card">Abteilungen <span>{departments.length}</span></div>
                <div className="stat-card warning">Warnungen <span>{totalAlerts}</span></div>
                <div className="stat-card critical">Kritisch <span>{critical}</span></div>
                <div className="stat-card">Ø Luftqualität <span>650 ppm</span></div>
            </div>

            {/* ── MAIN GRID ── */}
            <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 20 }}>

                {/* DEPARTMENT ALERTS */}
                <div className="card">
                    <h3>Grenzwertverletzungen nach Abteilung</h3>

                    {departments.map(dep => (
                        <div key={dep.name} style={{
                            display: "flex",
                            justifyContent: "space-between",
                            marginTop: 12,
                            padding: 10,
                            background: "#1e293b",
                            borderRadius: 8
                        }}>
                            <span>{dep.name}</span>
                            <span>{dep.alerts} Alerts</span>
                        </div>
                    ))}
                </div>

                {/* TRENDS */}
                <div className="card">
                    <h3>Trendindikatoren</h3>

                    {departments.map(dep => (
                        <div key={dep.name} style={{
                            display: "flex",
                            justifyContent: "space-between",
                            marginTop: 12,
                            padding: 10,
                            background: "#1e293b",
                            borderRadius: 8
                        }}>
                            <span>{dep.name}</span>
                            <span style={{ color: trendColor[dep.trend] }}>
                                {dep.trend === "up" && "Verbesserung"}
                                {dep.trend === "stable" && "Stabil"}
                                {dep.trend === "down" && "Verschlechterung"}
                            </span>
                        </div>
                    ))}
                </div>

            </div>

            <FooterComponent />
        </div>
    );
};

export default CompanyDashboard;