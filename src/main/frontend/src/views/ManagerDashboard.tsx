import React, {useState} from "react";
import NavbarComponent from "../components/NavbarComponent";
import {FooterComponent} from "../components/FooterComponent";
import "../styles/dashboard.css";
import {RoomStatus} from "../utilities/climateApi";

// ── MOCK DATA ──
const rooms = [
    {
        id: 1,
        name: "Büro 1.01",
        floor: 1,
        capacity: 8,
        status: "ok",
        sensors: {temperature: 23.4, humidity: 58, airQuality: 420}
    },
    {
        id: 2,
        name: "Konferenz 2.A",
        floor: 2,
        capacity: 20,
        status: "warning",
        sensors: {temperature: 27.1, humidity: 72, airQuality: 810}
    },
    {
        id: 3,
        name: "Kantine",
        floor: 1,
        capacity: 50,
        status: "critical",
        sensors: {temperature: 24.0, humidity: 65, airQuality: 950}
    },
    {
        id: 4,
        name: "Büro 1.02",
        floor: 1,
        capacity: 6,
        status: "ok",
        sensors: {temperature: 21.8, humidity: 45, airQuality: 390}
    },
    {
        id: 5,
        name: "Serverraum",
        floor: 0,
        capacity: 0,
        status: "ok",
        sensors: {temperature: 19.2, humidity: 35, airQuality: 350}
    },
    {
        id: 6,
        name: "Besprechung 3.B",
        floor: 3,
        capacity: 10,
        status: "ok",
        sensors: {temperature: 22.5, humidity: 55, airQuality: 440}
    }
];

const alerts = [
    {id: 1, room: "Konferenz 2.A", text: "Luftfeuchtigkeit 72%"},
    {id: 2, room: "Kantine", text: "CO₂ 950 ppm"}
];

const absences = [
    { id: 1, name: "Max Mustermann", from: "01.05", to: "05.05" },
    { id: 2, name: "Anna Schmidt", from: "03.05", to: "04.05" },
];

// COLORS
const STATUS_COLOR: any = {
    ok: "#22c55e",
    warning: "#f59e0b",
    critical: "#ef4444",
};

// ROOM CARD
interface RoomCardProps {
    key?: number
}

const RoomCard = ({room, key}: any) => {
    const sc = STATUS_COLOR[room.status];

    return (
        <div style={{
            background: "#0f172a",
            border: `1px solid ${room.status === "ok" ? "#1e293b" : sc}`,
            borderLeft: `4px solid ${sc}`,
            borderRadius: 10,
            padding: 16,
            boxShadow: room.status !== "ok" ? `0 0 20px ${sc}22` : "none"
        }}>
            <div style={{display: "flex", justifyContent: "space-between"}}>
                <div>
                    <b>{room.name}</b>
                    <div style={{fontSize: 12, color: "#64748b"}}>
                        Etage {room.floor}
                    </div>
                </div>

                <span style={{
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "center",
                    height: 24,
                    padding: "0 10px",
                    fontSize: 12,
                    fontWeight: 600,
                    color: sc,
                    background: `${sc}20`,
                    borderRadius: 999,
                    border: `1px solid ${sc}40`
                }}>
                    {room.status}
                </span>
            </div>

            <div style={{
                display: "grid",
                gridTemplateColumns: "1fr 1fr 1fr",
                marginTop: 10,
                textAlign: "center"
            }}>
                <div>🌡️ {room.sensors.temperature}°C</div>
                <div>💧 {room.sensors.humidity}%</div>
                <div>🌬️ {room.sensors.airQuality} ppm</div>
            </div>
        </div>
    );
};

type FilterKey = "all" | RoomStatus;

const ManagerDashboard: React.FC = () => {

    // ✅ FIX: Hook INSIDE component
    const [filter, setFilter] = useState<FilterKey>("all");

    const filtered = filter === "all"
        ? rooms
        : rooms.filter(r => r.status === filter);

    // ✅ FIX: FILTERS definiert
    const FILTERS: [FilterKey, string][] = [
        ["all", "Alle"],
        ["ok", "Normal"],
        ["warning", "Warnung"],
        ["critical", "Kritisch"]
    ];

    // STATS
    const stats = {
        total: rooms.length,
        warnings: rooms.filter(r => r.status === "warning").length,
        critical: rooms.filter(r => r.status === "critical").length,
        normal: rooms.filter(r => r.status === "ok").length
    };

    const percent = (value: number) =>
        (value / stats.total) * 100;

    return (
        <div className="dashboard">
            <NavbarComponent/>

            <h1 className="title">Raumklima Monitor</h1>

            {/* STATS */}
            <div className="stats-row">
                <div className="stat-card">Räume <span>{stats.total}</span></div>
                <div className="stat-card warning">Warnungen <span>{stats.warnings}</span></div>
                <div className="stat-card critical">Kritisch <span>{stats.critical}</span></div>
                <div className="stat-card">Ø Temperatur <span>23°</span></div>
            </div>

            {/* GRID */}
            <div className="main-grid">

                {/* STATUS */}
                <div className="card">
                    <h3>Räume nach Status</h3>

                    <div className="status-row">
                        <span>Normal</span>
                        <div className="bar">
                            <div style={{width: `${percent(stats.normal)}%`}} className="bar-ok"/>
                        </div>
                        <span>{stats.normal}</span>
                    </div>

                    <div className="status-row">
                        <span>Warnung</span>
                        <div className="bar">
                            <div style={{width: `${percent(stats.warnings)}%`}} className="bar-warning"/>
                        </div>
                        <span>{stats.warnings}</span>
                    </div>

                    <div className="status-row">
                        <span>Kritisch</span>
                        <div className="bar">
                            <div style={{width: `${percent(stats.critical)}%`}} className="bar-critical"/>
                        </div>
                        <span>{stats.critical}</span>
                    </div>
                </div>

                {/* ALERTS */}
                <div className="card">
                    <div className="card-header">
                        <h3>Aktive Alarme</h3>
                        <div className="badge">{alerts.length}</div>
                    </div>

                    {alerts.map((a) => (
                        <div key={a.id} className="alert-item">
                            <div>
                                <b>{a.room}</b>
                                <p>{a.text}</p>
                                <span className="time">vor 5 min</span>
                            </div>
                        </div>
                    ))}

                    {/* ABSENCES */}
                    <div style={{marginTop: 20}}>
                        <h3 style={{fontSize: 14, color: "#94a3b8"}}>Abwesenheiten</h3>

                        {absences.map(a => (
                            <div
                                key={a.id}
                                style={{
                                    background: "#1e293b",
                                    padding: 10,
                                    borderRadius: 8,
                                    marginTop: 8
                                }}
                            >
                                <b>{a.name}</b>
                                <div style={{fontSize: 12, color: "#64748b"}}>
                                    {a.from} - {a.to}
                                </div>
                            </div>
                        ))}
                    </div>
                </div>
            </div>

            {/* FILTER */}
            <div style={{display: "flex", gap: 10, margin: "20px 0"}}>
                {FILTERS.map(([key, label]) => (
                    <button
                        key={key}
                        onClick={() => setFilter(key)}
                        style={{
                            background: filter === key ? "#1e293b" : "transparent",
                            border: "1px solid #334155",
                            borderRadius: 20,
                            padding: "6px 12px",
                            color: filter === key ? "#fff" : "#64748b",
                            cursor: "pointer"
                        }}
                    >
                        {label}
                    </button>
                ))}
            </div>

            {/* ROOM CARDS */}
            <div style={{
                display: "grid",
                gridTemplateColumns: "repeat(auto-fill, minmax(260px, 1fr))",
                gap: 16,
                marginBottom: 40
            }}>
                {filtered.map(room => (
                    <RoomCard key={room.id} room={room}/>
                ))}
            </div>

            <FooterComponent/>
        </div>
    );
};

export default ManagerDashboard;