import React, { useEffect, useState } from "react";
import axios from "axios";
import {
    RoomClimate,
    ThresholdConfig,
    getRoomsWithClimate,
    getThresholds,
    updateThresholds
} from "../../utilities/buildingAdminApi";

const inputStyle: React.CSSProperties = {
    width: "100%",
    padding: 10,
    borderRadius: 8,
    border: "1px solid #334155",
    background: "#1e293b",
    color: "#fff",
    outline: "none"
};

const labelStyle: React.CSSProperties = {
    display: "block",
    marginBottom: 6,
    fontSize: 14,
    color: "#cbd5e1"
};

const rowStyle: React.CSSProperties = {
    display: "flex",
    gap: 12
};

const fieldWrapperStyle: React.CSSProperties = {
    flex: 1
};

const fieldsetStyle: React.CSSProperties = {
    marginTop: 20,
    border: "1px solid #334155",
    borderRadius: 8,
    padding: 16
};

const legendStyle: React.CSSProperties = {
    padding: "0 6px",
    color: "#fff"
};

const pageStyle: React.CSSProperties = {
    flex: 1,
    padding: 30,
    background: "#020817",
    color: "#fff"
};

const cardStyle: React.CSSProperties = {
    marginTop: 30,
    background: "#0f172a",
    padding: 24,
    borderRadius: 12,
    maxWidth: 500
};

const buttonStyle: React.CSSProperties = {
    marginTop: 24,
    padding: "10px 16px",
    border: "none",
    borderRadius: 8,
    background: "#3b82f6",
    color: "#fff",
    cursor: "pointer"
};

const disabledButtonStyle: React.CSSProperties = {
    ...buttonStyle,
    opacity: 0.6,
    cursor: "not-allowed"
};

const buildDefaultThresholds = (roomId: number): ThresholdConfig => ({
    roomId,
    temperatureMin: 18,
    temperatureMax: 26,
    humidityMin: 30,
    humidityMax: 60,
    airQualityMin: 800
});

const ThresholdConfigView: React.FC = () => {
    const [rooms, setRooms] = useState<RoomClimate[]>([]);
    const [selectedRoom, setSelectedRoom] = useState<RoomClimate | null>(null);
    const [thresholds, setThresholds] = useState<ThresholdConfig | null>(null);

    const [roomsLoading, setRoomsLoading] = useState(true);
    const [thresholdsLoading, setThresholdsLoading] = useState(false);
    const [saving, setSaving] = useState(false);

    const [errorMessage, setErrorMessage] = useState("");
    const [successMessage, setSuccessMessage] = useState("");

    useEffect(() => {
        setRoomsLoading(true);
        setErrorMessage("");

        getRoomsWithClimate()
            .then((response) => {
                const loadedRooms = response.data;
                setRooms(loadedRooms);

                if (loadedRooms.length > 0) {
                    setSelectedRoom(loadedRooms[0]);
                }
            })
            .catch((error) => {
                console.error("Loading rooms failed:", error);
                setErrorMessage("Rooms could not be loaded.");
            })
            .finally(() => {
                setRoomsLoading(false);
            });
    }, []);

    useEffect(() => {
        if (!selectedRoom) {
            setThresholds(null);
            return;
        }

        setThresholdsLoading(true);
        setThresholds(null);
        setErrorMessage("");
        setSuccessMessage("");

        getThresholds(selectedRoom.roomId)
            .then((response) => {
                setThresholds({
                    roomId: selectedRoom.roomId,
                    temperatureMin: response.data.temperatureMin ?? null,
                    temperatureMax: response.data.temperatureMax,
                    humidityMin: response.data.humidityMin ?? null,
                    humidityMax: response.data.humidityMax,
                    airQualityMin: response.data.airQualityMin ?? null
                });
            })
            .catch((error) => {
                console.error("Loading thresholds failed:", error);

                if (axios.isAxiosError(error) && error.response?.status === 404) {
                    setThresholds(buildDefaultThresholds(selectedRoom.roomId));
                } else {
                    setErrorMessage("Thresholds could not be loaded.");
                }
            })
            .finally(() => {
                setThresholdsLoading(false);
            });
    }, [selectedRoom]);

    const updateField = (field: keyof ThresholdConfig, value: number | null) => {
        if (!thresholds) {
            return;
        }

        setThresholds({
            ...thresholds,
            [field]: value
        });
    };

    const validateThresholds = () => {
        if (!thresholds) {
            return false;
        }

        setErrorMessage("");

        if (thresholds.temperatureMax == null || Number.isNaN(thresholds.temperatureMax)) {
            setErrorMessage("Temperature maximum is required.");
            return false;
        }

        if (thresholds.humidityMax == null || Number.isNaN(thresholds.humidityMax)) {
            setErrorMessage("Humidity maximum is required.");
            return false;
        }

        if (thresholds.temperatureMax < 10 || thresholds.temperatureMax > 35) {
            setErrorMessage("Temperature maximum must be between 10°C and 35°C.");
            return false;
        }

        if (
            thresholds.temperatureMin != null &&
            (thresholds.temperatureMin < 10 || thresholds.temperatureMin > 35)
        ) {
            setErrorMessage("Temperature minimum must be between 10°C and 35°C.");
            return false;
        }

        if (
            thresholds.temperatureMin != null &&
            thresholds.temperatureMin > thresholds.temperatureMax
        ) {
            setErrorMessage("Temperature minimum must be lower than or equal to maximum.");
            return false;
        }

        if (thresholds.humidityMax < 20 || thresholds.humidityMax > 80) {
            setErrorMessage("Humidity maximum must be between 20% and 80%.");
            return false;
        }

        if (
            thresholds.humidityMin != null &&
            (thresholds.humidityMin < 20 || thresholds.humidityMin > 80)
        ) {
            setErrorMessage("Humidity minimum must be between 20% and 80%.");
            return false;
        }

        if (
            thresholds.humidityMin != null &&
            thresholds.humidityMin > thresholds.humidityMax
        ) {
            setErrorMessage("Humidity minimum must be lower than or equal to maximum.");
            return false;
        }

        if (
            thresholds.airQualityMin != null &&
            (thresholds.airQualityMin < 300 || thresholds.airQualityMin > 2000)
        ) {
            setErrorMessage("Air quality threshold must be between 300 and 2000.");
            return false;
        }

        return true;
    };

    const handleSave = () => {
        if (!selectedRoom || !thresholds) {
            return;
        }

        setErrorMessage("");
        setSuccessMessage("");

        if (!validateThresholds()) {
            return;
        }

        setSaving(true);

        const payload: ThresholdConfig = {
            roomId: selectedRoom.roomId,
            temperatureMin: thresholds.temperatureMin,
            temperatureMax: thresholds.temperatureMax,
            humidityMin: thresholds.humidityMin,
            humidityMax: thresholds.humidityMax,
            airQualityMin: thresholds.airQualityMin
        };

        updateThresholds(selectedRoom.roomId, payload)
            .then((response) => {
                setThresholds({
                    roomId: selectedRoom.roomId,
                    temperatureMin: response.data.temperatureMin ?? null,
                    temperatureMax: response.data.temperatureMax,
                    humidityMin: response.data.humidityMin ?? null,
                    humidityMax: response.data.humidityMax,
                    airQualityMin: response.data.airQualityMin ?? null
                });
                setSuccessMessage("Thresholds saved successfully.");
            })
            .catch((error) => {
                console.error("Saving thresholds failed:", error);

                if (axios.isAxiosError(error)) {
                    const backendMessage =
                        typeof error.response?.data === "string"
                            ? error.response.data
                            : error.response?.data?.message || error.response?.data?.error;

                    setErrorMessage(backendMessage || "Thresholds could not be saved.");
                } else {
                    setErrorMessage("Thresholds could not be saved.");
                }
            })
            .finally(() => {
                setSaving(false);
            });
    };

    if (roomsLoading) {
        return (
            <div style={{ color: "white", padding: 30 }}>
                Loading rooms...
            </div>
        );
    }

    if (!selectedRoom) {
        return (
            <div style={{ color: "white", padding: 30 }}>
                No rooms available.
            </div>
        );
    }

    return (
        <div style={pageStyle}>
            <h1>Threshold Configuration</h1>

            <div style={{ marginTop: 20 }}>
                <label htmlFor="room-select" style={labelStyle}>
                    Select room:
                </label>

                <select
                    id="room-select"
                    value={selectedRoom.roomId}
                    onChange={(e) => {
                        const room = rooms.find(
                            (r) => r.roomId === Number(e.target.value)
                        );

                        if (room) {
                            setSelectedRoom(room);
                        }
                    }}
                    style={{
                        padding: 8,
                        borderRadius: 8,
                        background: "#1e293b",
                        color: "#fff",
                        border: "1px solid #334155"
                    }}
                >
                    {rooms.map((room) => (
                        <option key={room.roomId} value={room.roomId}>
                            {room.roomName}
                        </option>
                    ))}
                </select>
            </div>

            <div style={cardStyle}>
                <h3>{selectedRoom.roomName}</h3>

                {thresholdsLoading || !thresholds ? (
                    <div style={{ marginTop: 20, color: "#cbd5e1" }}>
                        Loading thresholds...
                    </div>
                ) : (
                    <>
                        <fieldset style={fieldsetStyle}>
                            <legend style={legendStyle}>
                                Temperature (10°C - 35°C)
                            </legend>

                            <div style={rowStyle}>
                                <div style={fieldWrapperStyle}>
                                    <label htmlFor="temperature-min" style={labelStyle}>
                                        Minimum
                                    </label>
                                    <input
                                        id="temperature-min"
                                        style={inputStyle}
                                        type="number"
                                        value={thresholds.temperatureMin ?? ""}
                                        onChange={(e) =>
                                            updateField(
                                                "temperatureMin",
                                                e.target.value === "" ? null : Number(e.target.value)
                                            )
                                        }
                                    />
                                </div>

                                <div style={fieldWrapperStyle}>
                                    <label htmlFor="temperature-max" style={labelStyle}>
                                        Maximum
                                    </label>
                                    <input
                                        id="temperature-max"
                                        style={inputStyle}
                                        type="number"
                                        value={thresholds.temperatureMax}
                                        onChange={(e) =>
                                            updateField(
                                                "temperatureMax",
                                                e.target.value === "" ? null : Number(e.target.value)
                                            )
                                        }
                                    />
                                </div>
                            </div>
                        </fieldset>

                        <fieldset style={fieldsetStyle}>
                            <legend style={legendStyle}>
                                Humidity (20% - 80%)
                            </legend>

                            <div style={rowStyle}>
                                <div style={fieldWrapperStyle}>
                                    <label htmlFor="humidity-min" style={labelStyle}>
                                        Minimum
                                    </label>
                                    <input
                                        id="humidity-min"
                                        style={inputStyle}
                                        type="number"
                                        value={thresholds.humidityMin ?? ""}
                                        onChange={(e) =>
                                            updateField(
                                                "humidityMin",
                                                e.target.value === "" ? null : Number(e.target.value)
                                            )
                                        }
                                    />
                                </div>

                                <div style={fieldWrapperStyle}>
                                    <label htmlFor="humidity-max" style={labelStyle}>
                                        Maximum
                                    </label>
                                    <input
                                        id="humidity-max"
                                        style={inputStyle}
                                        type="number"
                                        value={thresholds.humidityMax}
                                        onChange={(e) =>
                                            updateField(
                                                "humidityMax",
                                                e.target.value === "" ? null : Number(e.target.value)
                                            )
                                        }
                                    />
                                </div>
                            </div>
                        </fieldset>

                        <fieldset style={fieldsetStyle}>
                            <legend style={legendStyle}>
                                Air Quality (300 - 2000)
                            </legend>

                            <div style={rowStyle}>
                                <div style={fieldWrapperStyle}>
                                    <label htmlFor="air-quality-min" style={labelStyle}>
                                        Threshold
                                    </label>
                                    <input
                                        id="air-quality-min"
                                        style={inputStyle}
                                        type="number"
                                        value={thresholds.airQualityMin ?? ""}
                                        onChange={(e) =>
                                            updateField(
                                                "airQualityMin",
                                                e.target.value === "" ? null : Number(e.target.value)
                                            )
                                        }
                                    />
                                </div>
                            </div>
                        </fieldset>

                        {errorMessage && (
                            <div style={{ marginTop: 20, color: "#ef4444" }}>
                                {errorMessage}
                            </div>
                        )}

                        {successMessage && (
                            <div style={{ marginTop: 20, color: "#22c55e" }}>
                                {successMessage}
                            </div>
                        )}

                        <button
                            onClick={handleSave}
                            disabled={saving || thresholdsLoading}
                            style={saving || thresholdsLoading ? disabledButtonStyle : buttonStyle}
                        >
                            {saving ? "Saving..." : "Save thresholds"}
                        </button>
                    </>
                )}
            </div>
        </div>
    );
};

export default ThresholdConfigView;