import React, {
    useEffect,
    useMemo,
    useState
} from "react";

import NavbarComponent from "../components/NavbarComponent";
import { FooterComponent } from "../components/FooterComponent";

import "../styles/dashboard.css";

import {

    RoomStatus,

    DepartmentRoom,

    DepartmentAlert,

    DepartmentAbsence,

    DepartmentOverview,

    getDepartmentRooms,

    getDepartmentAlerts,

    getDepartmentAbsences,

    getDepartmentOverview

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
// TREND HELPER
// ─────────────────────────────────────────────

const getTrend = (
    room: DepartmentRoom
) => {

    if (
        (room.airQuality ?? 0) > 800
    ) {

        return {
            icon: "↗",
            color: "#ef4444",
            label: "Verschlechterung"
        };
    }

    if (
        (room.airQuality ?? 0) > 600
    ) {

        return {
            icon: "→",
            color: "#f59e0b",
            label: "Beobachten"
        };
    }

    return {
        icon: "↘",
        color: "#22c55e",
        label: "Stabil"
    };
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

    const trend =
        getTrend(room);

    return (

        <div
            style={{
                background:

                    room.roomType ===
                    "COMMON"

                        ? "#132033"

                        : "#0f172a",

                border:
                    `1px solid ${
                        status === "ok"
                            ? "#1e293b"
                            : sc
                    }`,

                borderLeft:
                    `4px solid ${sc}`,

                borderRadius: 12,

                padding: 18,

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
                    justifyContent: "space-between",
                    alignItems: "center"
                }}
            >

                <div>

                    <b
                        style={{
                            fontSize: 16
                        }}
                    >
                        {room.roomName}
                    </b>

                    <div
                        style={{
                            fontSize: 12,
                            color: "#64748b",
                            marginTop: 4
                        }}
                    >
                        Etage {room.floor}
                    </div>

                </div>

                <div
                    style={{
                        display: "flex",
                        gap: 8,
                        alignItems: "center"
                    }}
                >

                    {/* ROOM TYPE */}

                    <span
                        style={{
                            padding: "4px 10px",
                            borderRadius: 999,
                            background:

                                room.roomType ===
                                "COMMON"

                                    ? "#2563eb20"

                                    : "#334155",

                            color:

                                room.roomType ===
                                "COMMON"

                                    ? "#60a5fa"

                                    : "#cbd5e1",

                            fontSize: 11,
                            fontWeight: 700
                        }}
                    >
                        {room.roomType}
                    </span>

                    {/* STATUS */}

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

            </div>

            {/* SENSOR VALUES */}

            <div
                style={{
                    display: "grid",
                    gridTemplateColumns:
                        "1fr 1fr 1fr",
                    marginTop: 16,
                    textAlign: "center",
                    gap: 12
                }}
            >

                <div>
                    🌡️
                    <div
                        style={{
                            marginTop: 6
                        }}
                    >
                        {room.temperature ?? "-"}°C
                    </div>
                </div>

                <div>
                    💧
                    <div
                        style={{
                            marginTop: 6
                        }}
                    >
                        {room.humidity ?? "-"}%
                    </div>
                </div>

                <div>
                    🌬️
                    <div
                        style={{
                            marginTop: 6,
                            color: sc
                        }}
                    >
                        {room.airQuality ?? "-"} ppm
                    </div>
                </div>

            </div>

            {/* TREND */}

            <div
                style={{
                    marginTop: 18,
                    paddingTop: 12,
                    borderTop:
                        "1px solid #1e293b",

                    display: "flex",
                    justifyContent:
                        "space-between",

                    alignItems: "center"
                }}
            >

                <div
                    style={{
                        fontSize: 13,
                        color: "#94a3b8"
                    }}
                >
                    Trend
                </div>

                <div
                    style={{
                        display: "flex",
                        alignItems: "center",
                        gap: 6,
                        color: trend.color,
                        fontWeight: 600
                    }}
                >
                    {trend.icon}
                    {trend.label}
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
    | "ok"
    | "warning"
    | "critical"
    | "OFFICE"
    | "COMMON";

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

    const [overview, setOverview] =
        useState<DepartmentOverview | null>(null);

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

            getDepartmentAbsences(),

            getDepartmentOverview()

        ])

            .then(([roomsRes, alertsRes, absencesRes, overviewRes]) => {

                setRooms(
                    roomsRes.data
                );

                setAlerts(
                    alertsRes.data
                );

                setAbsences(
                    absencesRes.data
                );

                setOverview(
                    overviewRes.data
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

            : filter === "OFFICE" ||
            filter === "COMMON"

                ? rooms.filter(
                    r =>
                        r.roomType === filter
                )

                : rooms.filter(
                    r =>
                        getRoomStatus(r) === filter
                );

    const FILTERS:
        [FilterKey, string][] = [

        ["all", "Alle"],

        ["ok", "Normal"],

        ["warning", "Warnung"],

        ["critical", "Kritisch"],

        ["OFFICE", "Office"],

        ["COMMON", "Common"]
    ];

    // ─────────────────────────────────────────
    // KPI
    // ─────────────────────────────────────────

    const avgTemperature =
        useMemo(() => {

            if (rooms.length === 0) {
                return 0;
            }

            return (

                rooms.reduce(
                    (
                        sum,
                        r
                    ) =>

                        sum +
                        (r.temperature ?? 0),

                    0
                ) / rooms.length

            ).toFixed(1);

        }, [rooms]);

    const avgHumidity =
        useMemo(() => {

            if (rooms.length === 0) {
                return 0;
            }

            return (

                rooms.reduce(
                    (
                        sum,
                        r
                    ) =>

                        sum +
                        (r.humidity ?? 0),

                    0
                ) / rooms.length

            ).toFixed(1);

        }, [rooms]);

    const avgAir =
        useMemo(() => {

            if (rooms.length === 0) {
                return 0;
            }

            return (

                rooms.reduce(
                    (
                        sum,
                        r
                    ) =>

                        sum +
                        (r.airQuality ?? 0),

                    0
                ) / rooms.length

            ).toFixed(0);

        }, [rooms]);

    // ─────────────────────────────────────────
    // RENDER
    // ─────────────────────────────────────────

    return (

        <div className="dashboard">

            <NavbarComponent />

            <h1 className="title">
                Department Klima Dashboard
            </h1>

            {/* KPI */}

            <div className="stats-row">

                <div className="stat-card">

                    Räume

                    <span>
                        {overview?.totalRooms ?? 0}
                    </span>

                </div>

                <div className="stat-card">

                    OFFICE

                    <span>
                        {overview?.officeRooms ?? 0}
                    </span>

                </div>

                <div className="stat-card">

                    COMMON

                    <span>
                        {overview?.commonRooms ?? 0}
                    </span>

                </div>

                <div className="stat-card warning">

                    Aktive Alerts

                    <span>
                        {overview?.activeAlerts ?? 0}
                    </span>

                </div>

                <div className="stat-card critical">

                    Ø CO₂

                    <span>
                        {avgAir}
                    </span>

                </div>

                <div className="stat-card">

                    Ø Temperatur

                    <span>
                        {avgTemperature}°
                    </span>

                </div>

                <div className="stat-card">

                    Ø Luftfeuchte

                    <span>
                        {avgHumidity}%
                    </span>

                </div>

            </div>

            {/* MAIN GRID */}

            <div className="main-grid">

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

                    {alerts.length === 0 && (

                        <div
                            style={{
                                marginTop: 10,
                                color: "#64748b"
                            }}
                        >
                            Keine aktiven Alerts.
                        </div>

                    )}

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
                                    Wert:
                                    {" "}
                                    {a.actualValue}
                                </p>

                                <span className="time">

                                    {a.tipText ??
                                        "Keine Empfehlung vorhanden"}

                                </span>

                            </div>

                        </div>

                    ))}

                </div>

                {/* ABSENCES */}

                <div className="card">

                    <h3>
                        Abwesenheiten
                    </h3>

                    {absences.length === 0 && (

                        <div
                            style={{
                                marginTop: 10,
                                color: "#64748b"
                            }}
                        >
                            Keine aktiven Abwesenheiten.
                        </div>

                    )}

                    {absences.map((a) => (

                        <div
                            key={a.id}

                            style={{
                                background: "#1e293b",

                                padding: 12,

                                borderRadius: 10,

                                marginTop: 10
                            }}
                        >

                            <b>
                                {a.type}
                            </b>

                            <div
                                style={{
                                    fontSize: 12,
                                    color: "#64748b",
                                    marginTop: 4
                                }}
                            >
                                {new Date(
                                    a.startDate
                                ).toLocaleDateString()}

                                {" - "}

                                {new Date(
                                    a.endDate
                                ).toLocaleDateString()}
                            </div>

                        </div>

                    ))}

                </div>

            </div>

            {/* FILTERS */}

            <div
                style={{
                    display: "flex",
                    gap: 10,
                    margin: "24px 0",
                    flexWrap: "wrap"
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

                            padding: "8px 14px",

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

            {/* ROOMS */}

            <div
                style={{
                    display: "grid",

                    gridTemplateColumns:
                        "repeat(auto-fill, minmax(280px, 1fr))",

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