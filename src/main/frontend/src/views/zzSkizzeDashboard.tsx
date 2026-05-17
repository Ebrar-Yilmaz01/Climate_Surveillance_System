import React, { useState, useEffect } from "react";
import { Room, Alert, RoomStatus, getAllRooms, getAlerts, acknowledgeAlert } from "../utilities/climateApi";
import { useNavigate } from "react-router-dom";
import NavbarComponent from "../components/NavbarComponent";
import {FooterComponent} from "../components/FooterComponent";


// ── Mock data ─────────────────────────────────────────────────────────────────

const MOCK_ROOMS: Room[] = [
    { id: 1, name: "Büro 1.01",        floor: 1, capacity: 8,  sensors: { temperature: 23.4, humidity: 58, airQuality: 420 }, status: "ok" },
    { id: 2, name: "Konferenz 2.A",    floor: 2, capacity: 20, sensors: { temperature: 27.1, humidity: 72, airQuality: 810 }, status: "warning" },
    { id: 3, name: "Büro 1.02",        floor: 1, capacity: 6,  sensors: { temperature: 21.8, humidity: 45, airQuality: 390 }, status: "ok" },
    { id: 4, name: "Serverraum",       floor: 0, capacity: 0,  sensors: { temperature: 19.2, humidity: 35, airQuality: 350 }, status: "ok" },
    { id: 5, name: "Kantine",          floor: 1, capacity: 50, sensors: { temperature: 24.0, humidity: 65, airQuality: 950 }, status: "critical" },
    { id: 6, name: "Besprechung 3.B",  floor: 3, capacity: 10, sensors: { temperature: 22.5, humidity: 55, airQuality: 440 }, status: "ok" },
];

const MOCK_ALERTS: Alert[] = [
    { id: 1, roomName: "Konferenz 2.A", type: "humidity",   message: "Luftfeuchtigkeit 72% überschreitet Grenzwert (70%)",   time: "vor 5 min" },
    { id: 2, roomName: "Kantine",       type: "airQuality", message: "CO₂ 950 ppm – kritischer Wert (max 800 ppm)",          time: "vor 12 min" },
];

// ── Helpers ───────────────────────────────────────────────────────────────────



const STATUS_COLOR: Record<RoomStatus, string> = {
    ok: "#22c55e",
    warning: "#f59e0b",
    critical: "#ef4444",
};

const STATUS_LABEL: Record<RoomStatus, string> = {
    ok: "Normal",
    warning: "Warnung",
    critical: "Kritisch",
};

function airQualityMeta(ppm: number): { label: string; color: string } {
    if (ppm < 600) return { label: "Gut",     color: "#22c55e" };
    if (ppm < 800) return { label: "Mittel",  color: "#f59e0b" };
    return               { label: "Schlecht", color: "#ef4444" };
}

// ── Sub-components ────────────────────────────────────────────────────────────

interface SensorBadgeProps { icon: string; value: string; unit: string; color: string; }

const SensorBadge: React.FC<SensorBadgeProps> = ({ icon, value, unit, color }) => (
    <div style={{ display: "flex", flexDirection: "column", alignItems: "center", gap: 2 }}>
        <span style={{ fontSize: 18 }}>{icon}</span>
        <span style={{ fontFamily: "'JetBrains Mono', monospace", fontSize: 15, color, fontWeight: 700 }}>
      {value}<span style={{ fontSize: 11, fontWeight: 400, color: "#94a3b8" }}>{unit}</span>
    </span>
    </div>
);

interface RoomCardProps { room: Room; onClick: (room: Room) => void; }

const RoomCard: React.FC<RoomCardProps> = ({ room, onClick }) => {
    const sc = STATUS_COLOR[room.status];
    const aq = airQualityMeta(room.sensors.airQuality);

    return (
        <div
            onClick={() => onClick(room)}
            style={{
                background: "#0f172a",
                border: `1px solid ${room.status === "ok" ? "#1e293b" : sc}`,
                borderLeft: `4px solid ${sc}`,
                borderRadius: 10, padding: "18px 20px", cursor: "pointer",
                transition: "transform .15s, box-shadow .15s", position: "relative", overflow: "hidden",
            }}
            onMouseEnter={e => {
                (e.currentTarget as HTMLDivElement).style.transform = "translateY(-2px)";
                (e.currentTarget as HTMLDivElement).style.boxShadow = `0 8px 30px ${sc}22`;
            }}
            onMouseLeave={e => {
                (e.currentTarget as HTMLDivElement).style.transform = "";
                (e.currentTarget as HTMLDivElement).style.boxShadow = "";
            }}
        >
            <div style={{ position: "absolute", top: 0, right: 0, width: 80, height: 80,
                background: `radial-gradient(circle at top right, ${sc}18, transparent 70%)`, pointerEvents: "none" }} />

            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-start", marginBottom: 14 }}>
                <div>
                    <div style={{ fontWeight: 700, fontSize: 16, color: "#f1f5f9" }}>{room.name}</div>
                    <div style={{ fontSize: 12, color: "#475569", marginTop: 2 }}>
                        Etage {room.floor} · {room.capacity > 0 ? `max. ${room.capacity} Pers.` : "techn. Raum"}
                    </div>
                </div>
                <span style={{
                    fontSize: 11, fontWeight: 600, color: sc, background: `${sc}18`,
                    padding: "3px 10px", borderRadius: 20, border: `1px solid ${sc}44`,
                }}>
          {STATUS_LABEL[room.status]}
        </span>
            </div>

            <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr 1fr", gap: 8,
                background: "#080f1e", borderRadius: 8, padding: "12px 8px" }}>
                <SensorBadge icon="🌡️" value={room.sensors.temperature.toFixed(1)} unit="°C"
                             color={room.sensors.temperature > 26 ? "#f59e0b" : "#94a3b8"} />
                <SensorBadge icon="💧" value={String(room.sensors.humidity)} unit="%"
                             color={room.sensors.humidity > 70 ? "#f59e0b" : "#94a3b8"} />
                <SensorBadge icon="🌬️" value={String(room.sensors.airQuality)} unit=" ppm" color={aq.color} />
            </div>
        </div>
    );
};

interface AlertItemProps { alert: Alert; onDismiss: (id: number) => void; }

const AlertItem: React.FC<AlertItemProps> = ({ alert, onDismiss }) => {
    const colors: Record<string, string> = { humidity: "#3b82f6", airQuality: "#f59e0b", temperature: "#ef4444" };
    const c = colors[alert.type] ?? "#94a3b8";
    return (
        <div style={{ display: "flex", alignItems: "flex-start", gap: 12, padding: "12px 16px",
            background: `${c}0d`, borderLeft: `3px solid ${c}`, borderRadius: "0 8px 8px 0", marginBottom: 8 }}>
            <div style={{ flex: 1 }}>
                <div style={{ fontWeight: 600, fontSize: 13, color: "#f1f5f9" }}>{alert.roomName}</div>
                <div style={{ fontSize: 12, color: "#94a3b8", marginTop: 2 }}>{alert.message}</div>
                <div style={{ fontSize: 11, color: "#475569", marginTop: 4 }}>{alert.time}</div>
            </div>
            <button onClick={() => onDismiss(alert.id)} style={{
                background: "none", border: "none", color: "#475569", cursor: "pointer", fontSize: 16, padding: 0,
            }}>✕</button>
        </div>
    );
};

interface StatCardProps { label: string; value: number | string; accent?: string; }

const StatCard: React.FC<StatCardProps> = ({ label, value, accent }) => (
    <div style={{ background: "#0f172a", border: "1px solid #1e293b", borderRadius: 10,
        padding: "16px 20px", flex: 1, minWidth: 140 }}>
        <div style={{ fontSize: 11, color: "#475569", textTransform: "uppercase", letterSpacing: ".08em", marginBottom: 6 }}>{label}</div>
        <div style={{ fontSize: 28, fontWeight: 800, color: accent ?? "#f1f5f9",
            fontFamily: "'JetBrains Mono', monospace" }}>{value}</div>
    </div>
);

// ── Dashboard ─────────────────────────────────────────────────────────────────

type FilterKey = "all" | RoomStatus;

interface DashboardProps { onSelectRoom?: (room: Room) => void; }

const Dashboard: React.FC<DashboardProps> = ({ onSelectRoom }) => {
    const navigate = useNavigate();

    const [rooms, setRooms]   = useState<Room[]>(MOCK_ROOMS);
    const [alerts, setAlerts] = useState<Alert[]>(MOCK_ALERTS);
    const [filter, setFilter] = useState<FilterKey>("all");
    const [loading, setLoading] = useState(false);

    useEffect(() => {
        // Replace mocks with real calls:
        // setLoading(true);
        // getAllRooms().then(r => setRooms(r.data)).finally(() => setLoading(false));
        // getAlerts().then(r => setAlerts(r.data));
    }, []);

    const dismissAlert = (id: number): void => {
        // acknowledgeAlert(id);
        setAlerts(prev => prev.filter(a => a.id !== id));
    };

    const filtered = filter === "all" ? rooms : rooms.filter(r => r.status === filter);
    const critical = rooms.filter(r => r.status === "critical").length;
    const warnings = rooms.filter(r => r.status === "warning").length;
    const avgTemp  = (rooms.reduce((s, r) => s + r.sensors.temperature, 0) / rooms.length).toFixed(1);

    const FILTERS: [FilterKey, string][] = [["all", "Alle"], ["ok", "Normal"], ["warning", "Warnung"], ["critical", "Kritisch"]];

    return (
        <div style={{ minHeight: "100vh", background: "#020817", color: "#f1f5f9",
            fontFamily: "'IBM Plex Sans', 'Segoe UI', sans-serif", padding: "28px 32px" }}>

            <NavbarComponent/>

            <div style={{display: "flex", alignItems: "center", gap: 16, marginBottom: 28}}>

                <button
                    onClick={() => navigate("/")}
                    style={{
                        background: "#0f172a",
                        border: "1px solid #1e293b",
                        color: "#94a3b8",
                        borderRadius: 8,
                        padding: "8px 16px",
                        cursor: "pointer",
                        fontSize: 14
                    }}
                >
                    ← Zurück
                </button>

                <div>
                    <h1 style={{
                        margin: 0, fontSize: 26, fontWeight: 800, letterSpacing: "-.5px",
                        background: "linear-gradient(90deg, #e2e8f0, #64748b)",
                        WebkitBackgroundClip: "text", WebkitTextFillColor: "transparent"
                    }}>
                        Raumklima Monitor
                    </h1>
                    <p style={{margin: "4px 0 0", fontSize: 13, color: "#475569"}}>
                        Echtzeit-Überwachung · {rooms.length} Räume aktiv
                    </p>
                </div>
                <div style={{display: "flex", alignItems: "center", gap: 8}}>
          <span style={{
              width: 8, height: 8, borderRadius: "50%", background: "#22c55e",
              boxShadow: "0 0 8px #22c55e", display: "inline-block"
          }}/>
                    <span style={{fontSize: 13, color: "#64748b"}}>Live</span>
                </div>
            </div>

            <div style={{display: "flex", gap: 12, marginBottom: 24, flexWrap: "wrap"}}>
                <StatCard label="Räume gesamt" value={rooms.length}/>
                <StatCard label="Warnungen" value={warnings} accent="#f59e0b"/>
                <StatCard label="Kritisch" value={critical} accent="#ef4444"/>
                <StatCard label="Ø Temperatur" value={`${avgTemp}°`} accent="#60a5fa"/>
            </div>

            <div style={{ display: "grid", gridTemplateColumns: "1fr 320px", gap: 24, alignItems: "start" }}>
                <div>
                    <div style={{ display: "flex", gap: 8, marginBottom: 18 }}>
                        {FILTERS.map(([key, label]) => (
                            <button key={key} onClick={() => setFilter(key)} style={{
                                padding: "6px 16px", borderRadius: 20, fontSize: 13, fontWeight: 600, cursor: "pointer",
                                border:      filter === key ? "1px solid #334155"  : "1px solid transparent",
                                background:  filter === key ? "#1e293b"            : "transparent",
                                color:       filter === key ? "#f1f5f9"            : "#475569",
                                transition: "all .15s",
                            }}>{label}</button>
                        ))}
                    </div>

                    {loading ? (
                        <div style={{ color: "#475569", padding: 40, textAlign: "center" }}>Lade Raumdaten…</div>
                    ) : (
                        <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fill, minmax(260px, 1fr))", gap: 14 }}>
                            {filtered.map(room => (
                                <RoomCard key={room.id} room={room} onClick={onSelectRoom ?? (() => {})} />
                            ))}
                        </div>
                    )}
                </div>

                <div style={{ background: "#0f172a", border: "1px solid #1e293b", borderRadius: 12, padding: "20px" }}>
                    <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 16 }}>
                        <h2 style={{ margin: 0, fontSize: 14, fontWeight: 700, color: "#94a3b8",
                            textTransform: "uppercase", letterSpacing: ".08em" }}>Aktive Alarme</h2>
                        {alerts.length > 0 && (
                            <span style={{ background: "#ef4444", color: "#fff", borderRadius: "50%",
                                width: 20, height: 20, fontSize: 11, fontWeight: 700,
                                display: "flex", alignItems: "center", justifyContent: "center" }}>
                {alerts.length}
              </span>
                        )}
                    </div>
                    {alerts.length === 0 ? (
                        <div style={{ textAlign: "center", padding: "30px 0", color: "#334155" }}>
                            <div style={{ fontSize: 28, marginBottom: 8 }}>✅</div>
                            <div style={{ fontSize: 13 }}>Keine aktiven Alarme</div>
                        </div>
                    ) : (
                        alerts.map(a => <AlertItem key={a.id} alert={a} onDismiss={dismissAlert} />)
                    )}
                </div>
            </div>

            <FooterComponent/>
        </div>
    );
};

export default Dashboard;