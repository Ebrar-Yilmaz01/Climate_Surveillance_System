import React, {
    useEffect,
    useState
} from "react";

import {

    Raspberry,

    SensorStation,

    Room,

    getRaspberries,

    getSensorStations,

    getRooms,

    createRaspberry,

    createSensorStation,

    updateRaspberry,

    updateSensorStation,

    deleteRaspberry,

    deleteSensorStation,

    assignRaspberryRoom,

    assignSensorStationRoom

} from "../../utilities/systemAdminApi";

// ─────────────────────────────────────────────
// INPUT STYLE
// ─────────────────────────────────────────────

const inputStyle: React.CSSProperties = {

    background: "#1e293b",

    border: "1px solid #334155",

    borderRadius: 8,

    padding: "10px 12px",

    color: "#fff",

    outline: "none"
};

// ─────────────────────────────────────────────
// COMPONENT
// ─────────────────────────────────────────────

const DeviceManagementView: React.FC = () => {

    // ─────────────────────────────────────────
    // STATE
    // ─────────────────────────────────────────

    const [edgeDevices, setEdgeDevices] =
        useState<Raspberry[]>([]);

    const [sensorStations, setSensorStations] =
        useState<SensorStation[]>([]);

    const [rooms, setRooms] =
        useState<Room[]>([]);

    const [loading, setLoading] =
        useState(true);

    const [editingId, setEditingId] =
        useState<number | null>(null);

    const [errorMessage, setErrorMessage] =
        useState("");

    // CREATE FORM

    const [edgeDeviceName, setEdgeDeviceName] =
        useState("");

    const [edgeRoomId, setEdgeRoomId] =
        useState<number | null>(null);

    const [sensorName, setSensorName] =
        useState("");

    const [sensorRoomId, setSensorRoomId] =
        useState<number | null>(null);

    // ─────────────────────────────────────────
    // LOAD DATA
    // ─────────────────────────────────────────

    const loadDevices = () => {

        Promise.all<any>([

            getRaspberries(),

            getSensorStations(),

            getRooms()

        ])

            .then(([raspberryRes, sensorRes, roomRes]) => {

                setEdgeDevices(
                    raspberryRes.data
                );

                setSensorStations(
                    sensorRes.data
                );

                setRooms(
                    roomRes.data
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
    // CREATE EDGE DEVICE
    // ─────────────────────────────────────────

    const handleCreateEdgeDevice = () => {

        setErrorMessage("");

        if (
            !edgeDeviceName.trim()
        ) {

            setErrorMessage(
                "Edge Device benötigt Namen."
            );

            return;
        }

        const duplicate = edgeDevices.find(

            (d) =>

                d.name
                    .trim()
                    .toLowerCase() ===

                edgeDeviceName
                    .trim()
                    .toLowerCase()
        );

        if (duplicate) {

            setErrorMessage(
                "Edge Device existiert bereits."
            );

            return;
        }

        createRaspberry({

            name: edgeDeviceName,

            roomId: edgeRoomId

        })

            .then(() => {

                setEdgeDeviceName("");

                setEdgeRoomId(null);

                loadDevices();

            })

            .catch(() => {

                setErrorMessage(
                    "Edge Device konnte nicht erstellt werden."
                );
            });
    };

    // ─────────────────────────────────────────
    // CREATE SENSOR STATION
    // ─────────────────────────────────────────

    const handleCreateSensorStation = () => {

        setErrorMessage("");

        if (
            !sensorName.trim()
        ) {

            setErrorMessage(
                "Sensorstation benötigt Namen."
            );

            return;
        }

        const duplicate = sensorStations.find(

            (s) =>

                s.name
                    .trim()
                    .toLowerCase() ===

                sensorName
                    .trim()
                    .toLowerCase()
        );

        if (duplicate) {

            setErrorMessage(
                "Sensorstation existiert bereits."
            );

            return;
        }

        createSensorStation({

            name: sensorName,

            roomId: sensorRoomId

        })

            .then(() => {

                setSensorName("");

                setSensorRoomId(null);

                loadDevices();

            })

            .catch(() => {

                setErrorMessage(
                    "Sensorstation konnte nicht erstellt werden."
                );
            });
    };

    // ─────────────────────────────────────────
    // UPDATE EDGE DEVICE
    // ─────────────────────────────────────────

    const handleUpdateEdgeDevice = (
        device: Raspberry
    ) => {

        updateRaspberry(

            device.id,

            {

                name: device.name,

                status: device.status,

                lastHeartbeat: device.lastHeartbeat,

                notifyBaseUrl: device.notifyBaseUrl
            }

        )

            .then(() => {

                return assignRaspberryRoom(

                    device.id,

                    device.roomId
                );
            })

            .then(() => {

                setEditingId(null);

                loadDevices();

            })

            .catch(() => {

                setErrorMessage(
                    "Edge Device konnte nicht gespeichert werden."
                );
            });
    };

    // ─────────────────────────────────────────
    // UPDATE SENSOR STATION
    // ─────────────────────────────────────────

    const handleUpdateSensorStation = (
        sensor: SensorStation
    ) => {

        updateSensorStation(

            sensor.id,

            {

                name: sensor.name,

                status: sensor.status
            }

        )

            .then(() => {

                return assignSensorStationRoom(

                    sensor.id,

                    sensor.roomId
                );
            })

            .then(() => {

                setEditingId(null);

                loadDevices();

            })

            .catch(() => {

                setErrorMessage(
                    "Sensorstation konnte nicht gespeichert werden."
                );
            });
    };

    // ─────────────────────────────────────────
    // DELETE EDGE DEVICE
    // ─────────────────────────────────────────

    const handleDeleteEdgeDevice = (
        id: number
    ) => {

        deleteRaspberry(id)

            .then(() => {

                setEdgeDevices(

                    prev =>

                        prev.filter(
                            (r) => r.id !== id
                        )
                );

            })

            .catch(() => {

                setErrorMessage(
                    "Edge Device konnte nicht gelöscht werden."
                );
            });
    };

    // ─────────────────────────────────────────
    // DELETE SENSOR STATION
    // ─────────────────────────────────────────

    const handleDeleteSensor = (
        id: number
    ) => {

        deleteSensorStation(id)

            .then(() => {

                setSensorStations(

                    prev =>

                        prev.filter(
                            (s) => s.id !== id
                        )
                );

            })

            .catch(() => {

                setErrorMessage(
                    "Sensorstation konnte nicht gelöscht werden."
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

            {errorMessage && (

                <div
                    style={{
                        color: "#ef4444",
                        marginTop: 20
                    }}
                >
                    {errorMessage}
                </div>

            )}

            {/* CREATE */}

            <div
                style={{
                    display: "flex",
                    gap: 12,
                    marginTop: 20,
                    flexWrap: "wrap"
                }}
            >

                {/* EDGE DEVICE */}

                <input
                    style={inputStyle}
                    placeholder="Edge Device Name"
                    value={edgeDeviceName}
                    onChange={(e) =>
                        setEdgeDeviceName(
                            e.target.value
                        )
                    }
                />

                <select
                    style={inputStyle}
                    value={edgeRoomId ?? ""}
                    onChange={(e) =>
                        setEdgeRoomId(
                            e.target.value
                                ? Number(e.target.value)
                                : null
                        )
                    }
                >

                    <option value="">
                        Raum wählen
                    </option>

                    {rooms.map((room) => (

                        <option
                            key={room.id}
                            value={room.id}
                        >
                            {room.name}
                        </option>

                    ))}

                </select>

                <button

                    onClick={
                        handleCreateEdgeDevice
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
                    + Edge Device
                </button>

                {/* SENSOR */}

                <input
                    style={inputStyle}
                    placeholder="Sensorstation Name"
                    value={sensorName}
                    onChange={(e) =>
                        setSensorName(
                            e.target.value
                        )
                    }
                />

                <select
                    style={inputStyle}
                    value={sensorRoomId ?? ""}
                    onChange={(e) =>
                        setSensorRoomId(
                            e.target.value
                                ? Number(e.target.value)
                                : null
                        )
                    }
                >

                    <option value="">
                        Raum wählen
                    </option>

                    {rooms.map((room) => (

                        <option
                            key={room.id}
                            value={room.id}
                        >
                            {room.name}
                        </option>

                    ))}

                </select>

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

            {/* EDGE DEVICES */}

            <h2
                style={{
                    marginTop: 40
                }}
            >
                Edge Devices
            </h2>

            {edgeDevices.map((device) => (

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

                        marginBottom: 12,

                        alignItems: "center"
                    }}
                >

                    {editingId ===
                    device.id ? (

                        <>

                            <input

                                style={inputStyle}

                                value={device.name}

                                onChange={(e) =>

                                    setEdgeDevices(

                                        edgeDevices.map((d) =>

                                            d.id === device.id

                                                ? {
                                                    ...d,
                                                    name:
                                                    e.target.value
                                                }

                                                : d
                                        )
                                    )
                                }
                            />

                            <select

                                style={inputStyle}

                                value={device.roomId ?? ""}

                                onChange={(e) =>

                                    setEdgeDevices(

                                        edgeDevices.map((d) =>

                                            d.id === device.id

                                                ? {
                                                    ...d,
                                                    roomId:
                                                        e.target.value
                                                            ? Number(e.target.value)
                                                            : null
                                                }

                                                : d
                                        )
                                    )
                                }

                            >

                                <option value="">
                                    Kein Raum
                                </option>

                                {rooms.map((room) => (

                                    <option
                                        key={room.id}
                                        value={room.id}
                                    >
                                        {room.name}
                                    </option>

                                ))}

                            </select>

                        </>

                    ) : (

                        <>

                            <span>
                                🖥️ {device.name}
                            </span>

                            <span>
                                {device.room?.name || "-"}
                            </span>

                        </>

                    )}

                    <span>

                        <span
                            style={{
                                background:
                                    device.status ===
                                    "ONLINE"

                                        ? "#14532d"

                                        : "#7f1d1d",

                                padding:
                                    "4px 8px",

                                borderRadius: 999
                            }}
                        >
                            {device.status}
                        </span>

                    </span>

                    <div
                        style={{
                            display: "flex",
                            gap: 8
                        }}
                    >

                        <button

                            onClick={() => {

                                if (
                                    editingId ===
                                    device.id
                                ) {

                                    handleUpdateEdgeDevice(
                                        device
                                    );

                                } else {

                                    setEditingId(
                                        device.id
                                    );
                                }
                            }}

                        >
                            {editingId ===
                            device.id

                                ? "💾"

                                : "✏️"}
                        </button>

                        <button

                            onClick={() =>
                                handleDeleteEdgeDevice(
                                    device.id
                                )
                            }

                            style={{
                                color: "#ef4444"
                            }}
                        >
                            ✕
                        </button>

                    </div>

                </div>

            ))}

            {/* SENSOR STATIONS */}

            <h2
                style={{
                    marginTop: 40
                }}
            >
                Sensorstationen
            </h2>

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

                        marginBottom: 12,

                        alignItems: "center"
                    }}
                >

                    {editingId ===
                    sensor.id ? (

                        <>

                            <input

                                style={inputStyle}

                                value={sensor.name}

                                onChange={(e) =>

                                    setSensorStations(

                                        sensorStations.map((s) =>

                                            s.id === sensor.id

                                                ? {
                                                    ...s,
                                                    name:
                                                    e.target.value
                                                }

                                                : s
                                        )
                                    )
                                }
                            />

                            <select

                                style={inputStyle}

                                value={sensor.roomId ?? ""}

                                onChange={(e) =>

                                    setSensorStations(

                                        sensorStations.map((s) =>

                                            s.id === sensor.id

                                                ? {
                                                    ...s,
                                                    roomId:
                                                        e.target.value
                                                            ? Number(e.target.value)
                                                            : null
                                                }

                                                : s
                                        )
                                    )
                                }

                            >

                                <option value="">
                                    Kein Raum
                                </option>

                                {rooms.map((room) => (

                                    <option
                                        key={room.id}
                                        value={room.id}
                                    >
                                        {room.name}
                                    </option>

                                ))}

                            </select>

                        </>

                    ) : (

                        <>

                            <span>
                                📡 {sensor.name}
                            </span>

                            <span>
                                {
                                    rooms.find(
                                        (r) =>
                                            r.id ===
                                            sensor.roomId
                                    )?.name || "-"
                                }
                            </span>

                        </>

                    )}

                    <span>

                        <span
                            style={{
                                background:
                                    sensor.status ===
                                    "ONLINE"

                                        ? "#14532d"

                                        : "#7f1d1d",

                                padding:
                                    "4px 8px",

                                borderRadius: 999
                            }}
                        >
                            {sensor.status}
                        </span>

                    </span>

                    <div
                        style={{
                            display: "flex",
                            gap: 8
                        }}
                    >

                        <button

                            onClick={() => {

                                if (
                                    editingId ===
                                    sensor.id
                                ) {

                                    handleUpdateSensorStation(
                                        sensor
                                    );

                                } else {

                                    setEditingId(
                                        sensor.id
                                    );
                                }
                            }}

                        >
                            {editingId ===
                            sensor.id

                                ? "💾"

                                : "✏️"}
                        </button>

                        <button

                            onClick={() =>
                                handleDeleteSensor(
                                    sensor.id
                                )
                            }

                            style={{
                                color: "#ef4444"
                            }}
                        >
                            ✕
                        </button>

                    </div>

                </div>

            ))}

        </div>

    );
};

export default DeviceManagementView;