import React, {
    useEffect,
    useState
} from "react";

import {

    RoomClimate,

    getRoomsWithClimate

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
                Raumbezogene Messdaten
            </h1>

            <div
                style={{

                    display: "grid",

                    gridTemplateColumns:
                        "repeat(auto-fill, minmax(280px, 1fr))",

                    gap: 20,

                    marginTop: 30
                }}
            >

                {rooms.map((room) => (

                    <div

                        key={room.roomId}

                        style={{

                            background: "#0f172a",

                            borderRadius: 12,

                            padding: 20,

                            borderLeft:

                                `4px solid ${
                                    statusColor(
                                        room.airQuality
                                    )
                                }`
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

                            <h3>
                                {room.roomName}
                            </h3>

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
                                🌡️ Temperatur:
                                {" "}
                                {room.temperature ?? "-"}°C
                            </div>

                            <div>
                                💧 Luftfeuchte:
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

                                ? "🔒 Privacy Mode aktiv"

                                : "📊 Historie & Alerts verfügbar"}

                        </div>

                        {/* TIMESTAMP */}
                        <div
                            style={{
                                marginTop: 12,

                                fontSize: 12,

                                color: "#64748b"
                            }}
                        >

                            Letzte Messung:
                            {" "}

                            {room.timestamp
                                ? new Date(
                                    room.timestamp
                                ).toLocaleString()
                                : "-"}

                        </div>

                    </div>

                ))}

            </div>

        </div>
    );
};

export default RoomDataView;