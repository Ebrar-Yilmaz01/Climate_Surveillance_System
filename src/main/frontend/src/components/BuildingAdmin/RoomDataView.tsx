import React, {
    useEffect,
    useState
} from "react";

import {

    RoomClimate,

    getRoomsWithClimate, getRoomHistory

} from "../../utilities/buildingAdminApi";

// ─────────────────────────────────────────────
// STATUS COLOR
// ─────────────────────────────────────────────

const statusColor = (
    ppm: number | null
) => {

    if (ppm === null) {
        return "#64748b";
    }

    if (ppm < 600) {
        return "#22c55e";
    }

    if (ppm < 800) {
        return "#f59e0b";
    }

    return "#ef4444";
};

// ─────────────────────────────────────────────
// COMPONENT
// ─────────────────────────────────────────────

const RoomDataView: React.FC = () => {

    // ─────────────────────────────────────────
    // STATE
    // ─────────────────────────────────────────

    const [rooms, setRooms] =
        useState<RoomClimate[]>([]);

    const [loading, setLoading] =
        useState(true);

    const [selectedDepartment, setSelectedDepartment] =
        useState("ALL");

    const [selectedRoomId, setSelectedRoomId] =
        useState<number | null>(null);

    const [historyData, setHistoryData] =
        useState<any[]>([]);

    // ─────────────────────────────────────────
    // LOAD DATA
    // ─────────────────────────────────────────

    useEffect(() => {

        getRoomsWithClimate()

            .then((response) => {

                setRooms(
                    response.data
                );

            })

            .catch((error) => {

                console.error(
                    "Failed loading room data:",
                    error
                );

            })

            .finally(() => {

                setLoading(false);

            });

    }, []);

    // ─────────────────────────────────────────
    // FILTER
    // ─────────────────────────────────────────

    const departments = [

        "ALL",

        ...new Set(

            rooms.map(
                (r) =>
                    String(
                        r.departmentId
                    )
            )
        )
    ];

    const filteredRooms =

        selectedDepartment === "ALL"

            ? rooms

            : rooms.filter(

                (r) =>

                    String(
                        r.departmentId
                    ) ===
                    selectedDepartment
            );

    // ─────────────────────────────────────────
    // LOADING
    // ─────────────────────────────────────────

    if (loading) {

        return (

            <div
                style={{
                    color: "white",
                    padding: 30
                }}
            >
                Lade Raumdaten...
            </div>
        );
    }

    // ─────────────────────────────────────────
    // RENDER
    // ─────────────────────────────────────────

    return (

        <div
            style={{
                flex: 1,

                padding: 30,

                background: "#020817",

                color: "#fff"
            }}
        >

            <h1>
                Spatial measurement data
            </h1>

            {/* FILTER */}

            <div
                style={{
                    marginTop: 20
                }}
            >

                <select

                    value={selectedDepartment}

                    onChange={(e) =>
                        setSelectedDepartment(
                            e.target.value
                        )
                    }

                    style={{
                        padding: 10,

                        borderRadius: 8,

                        background: "#1e293b",

                        color: "#fff",

                        border: "1px solid #334155"
                    }}
                >

                    {departments.map((department) => (

                        <option
                            key={department}
                            value={department}
                        >
                            {department === "ALL"

                                ? "All Departments"

                                : `Department ${department}`}
                        </option>

                    ))}

                </select>

            </div>

            {/* ROOM CARDS */}

            <div
                style={{

                    display: "grid",

                    gridTemplateColumns:
                        "repeat(auto-fill, minmax(280px, 1fr))",

                    gap: 20,

                    marginTop: 30
                }}
            >

                {filteredRooms.map((room) => (

                    <button

                        key={room.roomId}

                        type="button"

                        onClick={() => {

                            setSelectedRoomId(
                                room.roomId
                            );

                            getRoomHistory(
                                room.roomId
                            )

                                .then((response) => {

                                    setHistoryData(
                                        response.data.points
                                    );
                                })

                                .catch((error) => {

                                    console.error(
                                        "History loading failed:",
                                        error
                                    );
                                });
                        }}

                        style={{

                            background: "#0f172a",

                            borderRadius: 12,

                            padding: 20,

                            borderLeft:
                                `4px solid ${
                                    statusColor(
                                        room.airQuality
                                    )
                                }`,

                            border: "none",

                            textAlign: "left",

                            cursor: "pointer",

                            width: "100%"
                        }}
                    >

                        {/* HEADER */}

                        <div
                            style={{
                                display: "flex",

                                justifyContent:
                                    "space-between",

                                alignItems: "center"
                            }}
                        >

                            <div>

                                <h3
                                    style={{
                                        margin: 0
                                    }}
                                >
                                    {room.roomName}
                                </h3>

                                <div
                                    style={{
                                        marginTop: 4,

                                        fontSize: 12,

                                        color: "#64748b"
                                    }}
                                >
                                    Abteilung:
                                    {" "}
                                    {room.departmentId}
                                </div>

                            </div>

                            <span
                                style={{
                                    fontSize: 12,

                                    color: "#94a3b8"
                                }}
                            >
                                {room.roomType}
                            </span>

                        </div>

                        {/* VALUES */}

                        <div
                            style={{
                                marginTop: 14,

                                lineHeight: 1.9
                            }}
                        >

                            <div>
                                🌡️ Temperature:
                                {" "}
                                {room.temperature ?? "-"}°C
                            </div>

                            <div>
                                💧 Air Humidity:
                                {" "}
                                {room.humidity ?? "-"}%
                            </div>

                            <div
                                style={{
                                    color:
                                        statusColor(
                                            room.airQuality
                                        )
                                }}
                            >
                                🌬️ CO₂:
                                {" "}
                                {room.airQuality ?? "-"}
                                {" ppm"}
                            </div>

                        </div>

                        {/* PRIVACY */}

                        <div
                            style={{
                                marginTop: 14,

                                padding: 10,

                                borderRadius: 8,

                                background:
                                    room.privacyModeActive

                                        ? "#7f1d1d"

                                        : "#1e293b",

                                fontSize: 13,

                                color: "#cbd5e1"
                            }}
                        >

                            {room.privacyModeActive

                                ? "🔒 Privacy Mode active"

                                : "📊 History & Alerts available"}

                        </div>

                        {/* TIMESTAMP */}

                        <div
                            style={{
                                marginTop: 12,

                                fontSize: 12,

                                color: "#64748b"
                            }}
                        >

                            Last Measurement:
                            {selectedRoomId === room.roomId && (

                                <div
                                    style={{
                                        marginTop: 16,
                                        paddingTop: 12,
                                        borderTop: "1px solid #334155"
                                    }}
                                >

                                    <h4>
                                        History
                                    </h4>

                                    {historyData.map((point, index) => (

                                        <div
                                            key={index}
                                            style={{
                                                marginTop: 10,
                                                fontSize: 13,
                                                color: "#cbd5e1"
                                            }}
                                        >

                                            <div>
                                                {new Date(
                                                    point.timestamp
                                                ).toLocaleString()}
                                            </div>

                                            <div>
                                                🌡️ {point.temperature}°C
                                            </div>

                                            <div>
                                                💧 {point.humidity}%
                                            </div>

                                            <div>
                                                🌬️ {point.airQuality} ppm
                                            </div>

                                        </div>

                                    ))}

                                </div>
                            )}

                            {" "}

                            {room.timestamp
                                ? new Date(
                                    room.timestamp
                                ).toLocaleString()
                                : "-"}

                        </div>

                    </button>

                ))}

            </div>

        </div>
    );
};

export default RoomDataView;