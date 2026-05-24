import React, {
    useEffect,
    useState
} from "react";

import {

    RoomClimate,

    ThresholdConfig,

    getRoomsWithClimate,

    getThresholds,

    updateThresholds

} from "../../utilities/buildingAdminApi";

// ─────────────────────────────────────────────
// INPUT STYLE
// ─────────────────────────────────────────────

const inputStyle: React.CSSProperties = {

    width: "100%",

    padding: 10,

    borderRadius: 8,

    border: "1px solid #334155",

    background: "#1e293b",

    color: "#fff",

    outline: "none"
};

// ─────────────────────────────────────────────
// COMPONENT
// ─────────────────────────────────────────────

const ThresholdConfigView: React.FC = () => {

    // ─────────────────────────────────────────
    // STATE
    // ─────────────────────────────────────────

    const [rooms, setRooms] =
        useState<RoomClimate[]>([]);

    const [selectedRoom, setSelectedRoom] =
        useState<RoomClimate | null>(null);

    const [thresholds, setThresholds] =
        useState<ThresholdConfig | null>(null);

    const [loading, setLoading] =
        useState(true);

    const [saving, setSaving] =
        useState(false);

    const [errorMessage, setErrorMessage] =
        useState("");

    const [successMessage, setSuccessMessage] =
        useState("");

    // ─────────────────────────────────────────
    // LOAD ROOMS
    // ─────────────────────────────────────────

    useEffect(() => {

        getRoomsWithClimate()

            .then((response) => {

                const loadedRooms =
                    response.data;

                setRooms(
                    loadedRooms
                );

                if (
                    loadedRooms.length > 0
                ) {

                    setSelectedRoom(
                        loadedRooms[0]
                    );
                }

            })

            .catch((error) => {

                console.error(
                    "Loading rooms failed:",
                    error
                );

            })

            .finally(() => {

                setLoading(false);

            });

    }, []);

    // ─────────────────────────────────────────
    // LOAD THRESHOLDS
    // ─────────────────────────────────────────

    useEffect(() => {

        if (!selectedRoom) {
            return;
        }

        getThresholds(
            selectedRoom.roomId
        )

            .then((response) => {

                setThresholds(
                    response.data
                );

            })

            .catch((error) => {

                console.error(
                    "Loading thresholds failed:",
                    error
                );

            });

    }, [selectedRoom]);

    // ─────────────────────────────────────────
    // UPDATE FIELD
    // ─────────────────────────────────────────

    const updateField = (

        field: keyof ThresholdConfig,

        value: number

    ) => {

        if (!thresholds) {
            return;
        }

        setThresholds({

            ...thresholds,

            [field]: value
        });
    };

    // ─────────────────────────────────────────
    // VALIDATION
    // ─────────────────────────────────────────

    const validateThresholds = () => {

        if (!thresholds) {
            return false;
        }

        // TEMPERATURE

        if (

            thresholds.temperatureMin < 10 ||

            thresholds.temperatureMax > 35

        ) {

            setErrorMessage(
                "Temperatur muss zwischen 10°C und 35°C liegen."
            );

            return false;
        }

        if (

            thresholds.temperatureMin >=
            thresholds.temperatureMax

        ) {

            setErrorMessage(
                "Temperatur Min muss kleiner als Max sein."
            );

            return false;
        }

        // HUMIDITY

        if (

            thresholds.humidityMin < 20 ||

            thresholds.humidityMax > 80

        ) {

            setErrorMessage(
                "Luftfeuchte muss zwischen 20% und 80% liegen."
            );

            return false;
        }

        if (

            thresholds.humidityMin >=
            thresholds.humidityMax

        ) {

            setErrorMessage(
                "Luftfeuchte Min muss kleiner als Max sein."
            );

            return false;
        }

        // AIR QUALITY

        if (

            thresholds.airQualityMin < 300 ||

            thresholds.airQualityMax > 2000

        ) {

            setErrorMessage(
                "Luftqualität muss zwischen 300 und 2000 liegen."
            );

            return false;
        }

        if (

            thresholds.airQualityMin >=
            thresholds.airQualityMax

        ) {

            setErrorMessage(
                "Luftqualität Min muss kleiner als Max sein."
            );

            return false;
        }

        return true;
    };

    // ─────────────────────────────────────────
    // SAVE
    // ─────────────────────────────────────────

    const handleSave = () => {

        if (
            !selectedRoom ||
            !thresholds
        ) {

            return;
        }

        setErrorMessage("");
        setSuccessMessage("");

        const valid =
            validateThresholds();

        if (!valid) {
            return;
        }

        setSaving(true);

        updateThresholds(

            selectedRoom.roomId,

            {

                ...thresholds,

                roomId:
                selectedRoom.roomId
            }

        )

            .then((response) => {

                setThresholds(
                    response.data
                );

                setSuccessMessage(
                    "Grenzwerte erfolgreich gespeichert."
                );

            })

            .catch((error) => {

                console.error(
                    "Saving thresholds failed:",
                    error
                );

                setErrorMessage(
                    "Grenzwerte konnten nicht gespeichert werden."
                );

            })

            .finally(() => {

                setSaving(false);

            });
    };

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
                Lade Grenzwerte...
            </div>
        );
    }

    if (
        !selectedRoom ||
        !thresholds
    ) {

        return (

            <div
                style={{
                    color: "white",
                    padding: 30
                }}
            >
                Keine Räume verfügbar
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
                Grenzwertkonfiguration
            </h1>

            {/* ROOM SELECT */}

            <div
                style={{
                    marginTop: 20
                }}
            >

                <label>
                    Raum auswählen:
                </label>

                <select

                    value={selectedRoom.roomId}

                    onChange={(e) => {

                        const room =
                            rooms.find(

                                (r) =>

                                    r.roomId ===
                                    Number(
                                        e.target.value
                                    )
                            );

                        if (room) {

                            setSelectedRoom(
                                room
                            );
                        }
                    }}

                    style={{
                        marginLeft: 12,

                        padding: 8,

                        borderRadius: 8
                    }}
                >

                    {rooms.map((room) => (

                        <option
                            key={room.roomId}
                            value={room.roomId}
                        >
                            {room.roomName}
                        </option>

                    ))}

                </select>

            </div>

            {/* CONFIG */}

            <div
                style={{
                    marginTop: 30,

                    background: "#0f172a",

                    padding: 24,

                    borderRadius: 12,

                    maxWidth: 500
                }}
            >

                <h3>
                    {selectedRoom.roomName}
                </h3>

                {/* TEMPERATURE */}

                <div
                    style={{
                        marginTop: 20
                    }}
                >

                    <p>
                        🌡️ Temperatur (10°C - 35°C)
                    </p>

                    <div
                        style={{
                            display: "flex",
                            gap: 12
                        }}
                    >

                        <input

                            style={inputStyle}

                            type="number"

                            value={
                                thresholds.temperatureMin
                            }

                            onChange={(e) =>
                                updateField(
                                    "temperatureMin",
                                    Number(
                                        e.target.value
                                    )
                                )
                            }
                        />

                        <input

                            style={inputStyle}

                            type="number"

                            value={
                                thresholds.temperatureMax
                            }

                            onChange={(e) =>
                                updateField(
                                    "temperatureMax",
                                    Number(
                                        e.target.value
                                    )
                                )
                            }
                        />

                    </div>

                </div>

                {/* HUMIDITY */}

                <div
                    style={{
                        marginTop: 20
                    }}
                >

                    <p>
                        💧 Luftfeuchte (20% - 80%)
                    </p>

                    <div
                        style={{
                            display: "flex",
                            gap: 12
                        }}
                    >

                        <input

                            style={inputStyle}

                            type="number"

                            value={
                                thresholds.humidityMin
                            }

                            onChange={(e) =>
                                updateField(
                                    "humidityMin",
                                    Number(
                                        e.target.value
                                    )
                                )
                            }
                        />

                        <input

                            style={inputStyle}

                            type="number"

                            value={
                                thresholds.humidityMax
                            }

                            onChange={(e) =>
                                updateField(
                                    "humidityMax",
                                    Number(
                                        e.target.value
                                    )
                                )
                            }
                        />

                    </div>

                </div>

                {/* AIR QUALITY */}

                <div
                    style={{
                        marginTop: 20
                    }}
                >

                    <p>
                        🌬️ Luftqualität (300 - 2000)
                    </p>

                    <div
                        style={{
                            display: "flex",
                            gap: 12
                        }}
                    >

                        <input

                            style={inputStyle}

                            type="number"

                            value={
                                thresholds.airQualityMin
                            }

                            onChange={(e) =>
                                updateField(
                                    "airQualityMin",
                                    Number(
                                        e.target.value
                                    )
                                )
                            }
                        />

                        <input

                            style={inputStyle}

                            type="number"

                            value={
                                thresholds.airQualityMax
                            }

                            onChange={(e) =>
                                updateField(
                                    "airQualityMax",
                                    Number(
                                        e.target.value
                                    )
                                )
                            }
                        />

                    </div>

                </div>

                {/* ERROR */}

                {errorMessage && (

                    <div
                        style={{
                            marginTop: 20,
                            color: "#ef4444"
                        }}
                    >
                        {errorMessage}
                    </div>

                )}

                {/* SUCCESS */}

                {successMessage && (

                    <div
                        style={{
                            marginTop: 20,
                            color: "#22c55e"
                        }}
                    >
                        {successMessage}
                    </div>

                )}

                {/* SAVE */}

                <button

                    onClick={handleSave}

                    disabled={saving}

                    style={{

                        marginTop: 24,

                        padding: "10px 16px",

                        border: "none",

                        borderRadius: 8,

                        background: "#3b82f6",

                        color: "#fff",

                        cursor: "pointer"
                    }}
                >

                    {saving
                        ? "Speichern..."
                        : "Grenzwerte speichern"}

                </button>

            </div>

        </div>
    );
};

export default ThresholdConfigView;