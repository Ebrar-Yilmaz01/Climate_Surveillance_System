import React, {
    useEffect,
    useState
} from "react";

import NavbarComponent from "../components/NavbarComponent";
import { FooterComponent } from "../components/FooterComponent";

import "../styles/Dashboard.css";

import {

    RoomStatus,

    DepartmentRoom,

    DepartmentAlert,

    DepartmentAbsence,

    getDepartmentRooms,

    getDepartmentAlerts,

    getDepartmentAbsences

} from "../utilities/departmentApi";

// ─────────────────────────────────────────────
// STATUS COLORS
// ─────────────────────────────────────────────

const STATUS_COLOR: any = {

    ok: "#22c55e",

    warning: "#f59e0b",

    critical: "#ef4444",
};

// ─────────────────────────────────────────────
// STATUS HELPER
// ─────────────────────────────────────────────

const getRoomStatus = (
    room: DepartmentRoom
): RoomStatus => {

    if ((room.airQuality ?? 0) > 800) {
        return "critical";
    }

    if ((room.airQuality ?? 0) > 600) {
        return "warning";
    }

    return "ok";
};

// ─────────────────────────────────────────────
// ROOM CARD
// ─────────────────────────────────────────────

interface RoomCardProps {

    room: DepartmentRoom;
}

const RoomCard: React.FC<RoomCardProps> = ({
                                               room
                                           }) => {

    const status =
        getRoomStatus(room);

    const sc =
        STATUS_COLOR[status];

    return (

        <div
            style={{
                background: "#0f172a",

                border:
                    `1px solid ${
                        status === "ok"
                            ? "#1e293b"
                            : sc
                    }`,

                borderLeft:
                    `4px solid ${sc}`,

                borderRadius: 10,

                padding: 16,

                boxShadow:
                    status !== "ok"
                        ? `0 0 20px ${sc}22`
                        : "none"
            }}
        >

            {/* HEADER */}
            <div
                style={{
                    display: "flex",
                    justifyContent: "space-between"
                }}
            >

                <div>

                    <b>{room.roomName}</b>

                    <div
                        style={{
                            fontSize: 12,
                            color: "#64748b"
                        }}
                    >
                        Etage {room.floor}
                    </div>

                </div>

                {/* STATUS BADGE */}
                <span
                    style={{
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
                    }}
                >
                    {status}
                </span>

            </div>

            {/* SENSOR VALUES */}
            <div
                style={{
                    display: "grid",
                    gridTemplateColumns:
                        "1fr 1fr 1fr",

                    marginTop: 10,

                    textAlign: "center"
                }}
            >

                <div>
                    🌡️ {room.temperature}°C
                </div>

                <div>
                    💧 {room.humidity}%
                </div>

                <div>
                    🌬️ {room.airQuality} ppm
                </div>

            </div>

        </div>
    );
};

// ─────────────────────────────────────────────
// FILTER TYPE
// ─────────────────────────────────────────────

type FilterKey =
    | "all"
    | RoomStatus;

// ─────────────────────────────────────────────
// COMPONENT
// ─────────────────────────────────────────────

const ManagerDashboard: React.FC = () => {

    // ─────────────────────────────────────────
    // STATE
    // ─────────────────────────────────────────

    const [rooms, setRooms] =
        useState<DepartmentRoom[]>([]);

    const [alerts, setAlerts] =
        useState<DepartmentAlert[]>([]);

    const [absences, setAbsences] =
        useState<DepartmentAbsence[]>([]);

    const [loading, setLoading] =
        useState(true);

    const [filter, setFilter] =
        useState<FilterKey>("all");

    // ─────────────────────────────────────────
    // API CALLS
    // ─────────────────────────────────────────

    useEffect(() => {

        Promise.all<any>([

            getDepartmentRooms(),

            getDepartmentAlerts(),

            getDepartmentAbsences()

        ])

            .then(([roomsRes, alertsRes, absencesRes]) => {

                setRooms(
                    roomsRes.data
                );

                setAlerts(
                    alertsRes.data
                );

                setAbsences(
                    absencesRes.data
                );

            })

            .catch((error) => {

                console.error(
                    "ManagerDashboard Error:",
                    error
                );

            })

            .finally(() => {

                setLoading(false);

            });

    }, []);

    // ─────────────────────────────────────────
    // LOADING
    // ─────────────────────────────────────────

    if (loading) {

        return (

            <div
                style={{
                    color: "white",
                    padding: 40
                }}
            >
                Lade Daten...
            </div>
        );
    }

    // ─────────────────────────────────────────
    // FILTERS
    // ─────────────────────────────────────────

    const filtered =

        filter === "all"

            ? rooms

            : rooms.filter(

                r =>
                    getRoomStatus(r) === filter
            );

    const FILTERS:
        [FilterKey, string][] = [

        ["all", "Alle"],

        ["ok", "Normal"],

        ["warning", "Warnung"],

        ["critical", "Kritisch"]
    ];

    // ─────────────────────────────────────────
    // STATS
    // ─────────────────────────────────────────

    const stats = {

        total:
        rooms.length,

        warnings:
        rooms.filter(

            r =>
                getRoomStatus(r) === "warning"

        ).length,

        critical:
        rooms.filter(

            r =>
                getRoomStatus(r) === "critical"

        ).length,

        normal:
        rooms.filter(

            r =>
                getRoomStatus(r) === "ok"

        ).length
    };

    const percent = (
        value: number
    ) =>

        stats.total === 0

            ? 0

            : (value / stats.total) * 100;

    // ─────────────────────────────────────────
    // RENDER
    // ─────────────────────────────────────────

    return (

        <div className="dashboard">

            <NavbarComponent />

            <h1 className="title">
                Raumklima Monitor
            </h1>

            {/* STATS */}
            <div className="stats-row">

                <div className="stat-card">

                    Räume

                    <span>
                        {stats.total}
                    </span>

                </div>

                <div className="stat-card warning">

                    Warnungen

                    <span>
                        {stats.warnings}
                    </span>

                </div>

                <div className="stat-card critical">

                    Kritisch

                    <span>
                        {stats.critical}
                    </span>

                </div>

                <div className="stat-card">

                    Ø Temperatur

                    <span>

                        {rooms.length > 0

                            ? (

                                rooms.reduce(

                                    (
                                        sum,
                                        r
                                    ) =>

                                        sum +
                                        (r.temperature ?? 0),

                                    0

                                ) / rooms.length

                            ).toFixed(1)

                            : 0}°

                    </span>

                </div>

            </div>

            {/* MAIN GRID */}
            <div className="main-grid">

                {/* STATUS */}
                <div className="card">

                    <h3>
                        Räume nach Status
                    </h3>

                    {/* NORMAL */}
                    <div className="status-row">

                        <span>Normal</span>

                        <div className="bar">

                            <div
                                style={{
                                    width:
                                        `${percent(stats.normal)}%`
                                }}
                                className="bar-ok"
                            />

                        </div>

                        <span>
                            {stats.normal}
                        </span>

                    </div>

                    {/* WARNING */}
                    <div className="status-row">

                        <span>Warnung</span>

                        <div className="bar">

                            <div
                                style={{
                                    width:
                                        `${percent(stats.warnings)}%`
                                }}
                                className="bar-warning"
                            />

                        </div>

                        <span>
                            {stats.warnings}
                        </span>

                    </div>

                    {/* CRITICAL */}
                    <div className="status-row">

                        <span>Kritisch</span>

                        <div className="bar">

                            <div
                                style={{
                                    width:
                                        `${percent(stats.critical)}%`
                                }}
                                className="bar-critical"
                            />

                        </div>

                        <span>
                            {stats.critical}
                        </span>

                    </div>

                </div>

                {/* ALERTS */}
                <div className="card">

                    <div className="card-header">

                        <h3>
                            Aktive Alarme
                        </h3>

                        <div className="badge">
                            {alerts.length}
                        </div>

                    </div>

                    {alerts.map((a) => (

                        <div
                            key={a.id}
                            className="alert-item"
                        >

                            <div>

                                <b>
                                    {a.measurementType}
                                </b>

                                <p>
                                    Wert: {a.actualValue}
                                </p>

                                <span className="time">
                                    {a.tipText}
                                </span>

                            </div>

                        </div>

                    ))}

                    {/* ABSENCES */}
                    <div
                        style={{
                            marginTop: 20
                        }}
                    >

                        <h3
                            style={{
                                fontSize: 14,
                                color: "#94a3b8"
                            }}
                        >
                            Abwesenheiten
                        </h3>

                        {absences.map((a) => (

                            <div
                                key={a.id}

                                style={{
                                    background: "#1e293b",

                                    padding: 10,

                                    borderRadius: 8,

                                    marginTop: 8
                                }}
                            >

                                <b>
                                    {a.type}
                                </b>

                                <div
                                    style={{
                                        fontSize: 12,
                                        color: "#64748b"
                                    }}
                                >
                                    {a.startDate}
                                    {" - "}
                                    {a.endDate}
                                </div>

                            </div>

                        ))}

                    </div>

                </div>

            </div>

            {/* FILTER */}
            <div
                style={{
                    display: "flex",
                    gap: 10,
                    margin: "20px 0"
                }}
            >

                {FILTERS.map(([key, label]) => (

                    <button

                        key={key}

                        onClick={() =>
                            setFilter(key)
                        }

                        style={{

                            background:

                                filter === key

                                    ? "#1e293b"

                                    : "transparent",

                            border:
                                "1px solid #334155",

                            borderRadius: 20,

                            padding: "6px 12px",

                            color:

                                filter === key

                                    ? "#fff"

                                    : "#64748b",

                            cursor: "pointer"
                        }}
                    >

                        {label}

                    </button>

                ))}

            </div>

            {/* ROOM CARDS */}
            <div
                style={{
                    display: "grid",

                    gridTemplateColumns:
                        "repeat(auto-fill, minmax(260px, 1fr))",

                    gap: 16,

                    marginBottom: 40
                }}
            >

                {filtered.map((room) => (

                    <RoomCard
                        key={room.roomId}
                        room={room}
                    />

                ))}

            </div>

            <FooterComponent />

        </div>
    );
};

export default ManagerDashboard;