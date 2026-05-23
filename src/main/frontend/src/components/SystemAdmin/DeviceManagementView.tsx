import React, {
    useEffect,
    useState
} from "react";

import {

    Raspberry,

    SensorStation,

    getRaspberries,

    getSensorStations,

    createRaspberry,

    createSensorStation,

    deleteRaspberry,

    deleteSensorStation

} from "../../utilities/systemAdminApi";

// ─────────────────────────────────────────────
// COMPONENT
// ─────────────────────────────────────────────

const DeviceManagementView: React.FC = () => {

    // ─────────────────────────────────────────
    // STATE
    // ─────────────────────────────────────────

    const [raspberries, setRaspberries] =
        useState<Raspberry[]>([]);

    const [sensorStations, setSensorStations] =
        useState<SensorStation[]>([]);

    const [loading, setLoading] =
        useState(true);

    // FORM
    const [raspberryName, setRaspberryName] =
        useState("");

    const [sensorName, setSensorName] =
        useState("");

    // ─────────────────────────────────────────
    // LOAD DATA
    // ─────────────────────────────────────────

    const loadDevices = () => {

        Promise.all<any>([

            getRaspberries(),

            getSensorStations()

        ])

            .then(([raspberryRes, sensorRes]) => {

                setRaspberries(
                    raspberryRes.data
                );

                setSensorStations(
                    sensorRes.data
                );

            })

            .catch((error) => {

                console.error(
                    "Loading devices failed:",
                    error
                );

            })

            .finally(() => {

                setLoading(false);

            });
    };

    // ─────────────────────────────────────────
    // INITIAL LOAD
    // ─────────────────────────────────────────

    useEffect(() => {

        loadDevices();

    }, []);

    // ─────────────────────────────────────────
    // CREATE RASPBERRY
    // ─────────────────────────────────────────

    const handleCreateRaspberry = () => {

        if (!raspberryName) {
            return;
        }

        createRaspberry({

            name: raspberryName

        })

            .then(() => {

                setRaspberryName("");

                loadDevices();

            })

            .catch((error) => {

                console.error(
                    "Create raspberry failed:",
                    error
                );

            });
    };

    // ─────────────────────────────────────────
    // CREATE SENSOR STATION
    // ─────────────────────────────────────────

    const handleCreateSensorStation = () => {

        if (!sensorName) {
            return;
        }

        createSensorStation({

            name: sensorName

        })

            .then(() => {

                setSensorName("");

                loadDevices();

            })

            .catch((error) => {

                console.error(
                    "Create sensor failed:",
                    error
                );

            });
    };

    // ─────────────────────────────────────────
    // DELETE RASPBERRY
    // ─────────────────────────────────────────

    const handleDeleteRaspberry = (
        id: number
    ) => {

        deleteRaspberry(id)

            .then(() => {

                setRaspberries(

                    raspberries.filter(

                        (r) => r.id !== id
                    )
                );

            })

            .catch((error) => {

                console.error(
                    "Delete raspberry failed:",
                    error
                );

            });
    };

    // ─────────────────────────────────────────
    // DELETE SENSOR
    // ─────────────────────────────────────────

    const handleDeleteSensor = (
        id: number
    ) => {

        deleteSensorStation(id)

            .then(() => {

                setSensorStations(

                    sensorStations.filter(

                        (s) => s.id !== id
                    )
                );

            })

            .catch((error) => {

                console.error(
                    "Delete sensor failed:",
                    error
                );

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
                Lade Geräte...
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
                Gerätemanagement
            </h1>

            {/* ───────────────────────────── */}
            {/* CREATE */}
            {/* ───────────────────────────── */}

            <div
                style={{
                    display: "flex",
                    gap: 12,
                    marginTop: 20
                }}
            >

                {/* Raspberry */}
                <input
                    placeholder="Raspberry Name"

                    value={raspberryName}

                    onChange={(e) =>
                        setRaspberryName(
                            e.target.value
                        )
                    }
                />

                <button

                    onClick={
                        handleCreateRaspberry
                    }

                    style={{
                        padding: "12px 18px",

                        border: "none",

                        borderRadius: 8,

                        background: "#22c55e",

                        color: "#fff",

                        cursor: "pointer"
                    }}
                >
                    + Raspberry Pi
                </button>

                {/* Sensor */}
                <input
                    placeholder="Sensor Name"

                    value={sensorName}

                    onChange={(e) =>
                        setSensorName(
                            e.target.value
                        )
                    }
                />

                <button

                    onClick={
                        handleCreateSensorStation
                    }

                    style={{
                        padding: "12px 18px",

                        border: "none",

                        borderRadius: 8,

                        background: "#3b82f6",

                        color: "#fff",

                        cursor: "pointer"
                    }}
                >
                    + Sensorstation
                </button>

            </div>

            {/* ───────────────────────────── */}
            {/* RASPBERRIES */}
            {/* ───────────────────────────── */}

            <h2
                style={{
                    marginTop: 32
                }}
            >
                Raspberry Pis
            </h2>

            <div
                style={{
                    marginTop: 16
                }}
            >

                {raspberries.map((device) => (

                    <div

                        key={device.id}

                        style={{

                            display: "grid",

                            gridTemplateColumns:
                                "1fr 1fr 1fr auto",

                            gap: 12,

                            padding: 16,

                            background: "#0f172a",

                            borderRadius: 10,

                            marginBottom: 12
                        }}
                    >

                        <span>
                            🖥️ {device.name}
                        </span>

                        <span>
                            {device.deviceId}
                        </span>

                        <span>
                            {device.status}
                        </span>

                        <button

                            onClick={() =>
                                handleDeleteRaspberry(
                                    device.id
                                )
                            }

                            style={{
                                background: "none",

                                border: "none",

                                color: "#ef4444",

                                cursor: "pointer"
                            }}
                        >
                            ✕
                        </button>

                    </div>

                ))}

            </div>

            {/* ───────────────────────────── */}
            {/* SENSOR STATIONS */}
            {/* ───────────────────────────── */}

            <h2
                style={{
                    marginTop: 32
                }}
            >
                Sensorstationen
            </h2>

            <div
                style={{
                    marginTop: 16
                }}
            >

                {sensorStations.map((sensor) => (

                    <div

                        key={sensor.id}

                        style={{

                            display: "grid",

                            gridTemplateColumns:
                                "1fr 1fr 1fr auto",

                            gap: 12,

                            padding: 16,

                            background: "#0f172a",

                            borderRadius: 10,

                            marginBottom: 12
                        }}
                    >

                        <span>
                            📡 {sensor.name}
                        </span>

                        <span>
                            {sensor.deviceId}
                        </span>

                        <span>
                            {sensor.status}
                        </span>

                        <button

                            onClick={() =>
                                handleDeleteSensor(
                                    sensor.id
                                )
                            }

                            style={{
                                background: "none",

                                border: "none",

                                color: "#ef4444",

                                cursor: "pointer"
                            }}
                        >
                            ✕
                        </button>

                    </div>

                ))}

            </div>

        </div>
    );
};

export default DeviceManagementView;