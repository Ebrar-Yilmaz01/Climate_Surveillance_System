import React, {
    useEffect,
    useState
} from "react";

import {

    Building,

    Department,

    Room,

    getBuildings,

    getDepartments,

    getRooms,

    createBuilding,

    createDepartment,

    createRoom,

    updateBuilding,

    updateDepartment,

    updateRoom,

    deleteRoom,

    deleteBuilding,

    deleteDepartment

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

const BuildingStructureView: React.FC = () => {

    // ─────────────────────────────────────────
    // STATE
    // ─────────────────────────────────────────

    const [buildings, setBuildings] =
        useState<Building[]>([]);

    const [departments, setDepartments] =
        useState<Department[]>([]);

    const [rooms, setRooms] =
        useState<Room[]>([]);

    const [loading, setLoading] =
        useState(true);

    const [editingId, setEditingId] =
        useState<number | null>(null);

    const [errorMessage, setErrorMessage] =
        useState("");

    // ─────────────────────────────────────────
    // CREATE FORM
    // ─────────────────────────────────────────

    const [buildingName, setBuildingName] =
        useState("");

    const [buildingAddress, setBuildingAddress] =
        useState("");

    const [departmentName, setDepartmentName] =
        useState("");

    const [departmentBuildingId, setDepartmentBuildingId] =
        useState<number | null>(null);

    const [roomName, setRoomName] =
        useState("");

    const [roomType, setRoomType] =
        useState<"OFFICE" | "COMMON">(
            "OFFICE"
        );

    const [roomDepartmentId, setRoomDepartmentId] =
        useState<number | null>(null);

    const [roomMinOccupancy,
        setRoomMinOccupancy] =
        useState(5);

    // ─────────────────────────────────────────
    // LOAD DATA
    // ─────────────────────────────────────────

    const loadData = () => {

        Promise.all<any>([

            getBuildings(),

            getDepartments(),

            getRooms()

        ])

            .then(([buildingRes, departmentRes, roomRes]) => {

                setBuildings(buildingRes.data);

                setDepartments(departmentRes.data);

                setRooms(roomRes.data);

            })

            .catch((error) => {

                console.error(
                    "Loading structure failed:",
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

        loadData();

    }, []);

    // ─────────────────────────────────────────
    // CREATE BUILDING
    // ─────────────────────────────────────────

    const handleCreateBuilding = () => {

        setErrorMessage("");

        if (
            !buildingName.trim() ||
            !buildingAddress.trim()
        ) {

            setErrorMessage(
                "Gebäude benötigt Name und Adresse."
            );

            return;
        }

        createBuilding({

            name: buildingName,

            address: buildingAddress

        })

            .then(() => {

                setBuildingName("");

                setBuildingAddress("");

                loadData();

            })

            .catch((error) => {

                if (
                    error.response?.status === 409
                ) {

                    setErrorMessage(
                        "Gebäude existiert bereits."
                    );

                } else {

                    setErrorMessage(
                        "Gebäude konnte nicht erstellt werden."
                    );
                }
            });
    };

    // ─────────────────────────────────────────
    // CREATE DEPARTMENT
    // ─────────────────────────────────────────

    const handleCreateDepartment = () => {

        setErrorMessage("");

        if (
            !departmentName.trim() ||
            !departmentBuildingId
        ) {

            setErrorMessage(
                "Abteilung benötigt Gebäude."
            );

            return;
        }
        const duplicateDepartment =

            departments.find(

                (d) =>

                    d.buildingId ===
                    departmentBuildingId &&

                    d.name
                        .trim()
                        .toLowerCase() ===

                    departmentName
                        .trim()
                        .toLowerCase()
            );

        if (duplicateDepartment) {

            setErrorMessage(
                "Abteilung existiert bereits in diesem Gebäude."
            );

            return;
        }

        createDepartment({

            name: departmentName,

            buildingId:
            departmentBuildingId

        })

            .then(() => {

                setDepartmentName("");

                loadData();

            })

            .catch((error) => {

                if (
                    error.response?.status === 409
                ) {

                    setErrorMessage(
                        "Abteilung existiert bereits."
                    );

                } else {

                    setErrorMessage(
                        "Abteilung konnte nicht erstellt werden."
                    );
                }
            });
    };

    // ─────────────────────────────────────────
    // CREATE ROOM
    // ─────────────────────────────────────────

    const handleCreateRoom = () => {

        setErrorMessage("");

        if (
            !roomName.trim() ||
            !roomDepartmentId
        ) {

            setErrorMessage(
                "Raum benötigt Abteilung."
            );

            return;
        }

        if (

            roomType === "OFFICE" &&

            roomMinOccupancy < 5

        ) {

            setErrorMessage(
                "OFFICE Räume benötigen mindestens 5 Personen."
            );

            return;
        }

        const duplicateRoom =

            rooms.find(

                (r) =>

                    r.departmentId ===
                    roomDepartmentId &&

                    r.name
                        .trim()
                        .toLowerCase() ===

                    roomName
                        .trim()
                        .toLowerCase()
            );

        if (duplicateRoom) {

            setErrorMessage(
                "Raum existiert bereits in dieser Abteilung."
            );

            return;
        }

        createRoom({

            name: roomName,

            departmentId:
            roomDepartmentId,

            roomType: roomType,

            floor: 1,

            minOccupancy:
            roomMinOccupancy

        })

            .then(() => {

                setRoomName("");

                setRoomMinOccupancy(
                    5
                );

                loadData();

            })

            .catch((error) => {

                if (
                    error.response?.status === 409
                ) {

                    setErrorMessage(
                        "Raum existiert bereits."
                    );

                } else if (
                    error.response?.status === 400
                ) {

                    setErrorMessage(
                        error.response.data?.message ||
                        "Ungültige Raumeinstellungen."
                    );

                } else {

                    setErrorMessage(
                        "Raum konnte nicht erstellt werden."
                    );
                }
            });
    };

    // ─────────────────────────────────────────
    // UPDATE BUILDING
    // ─────────────────────────────────────────

    const handleUpdateBuilding = (
        building: Building
    ) => {

        if (
            !building.name.trim() ||
            !building.address.trim()
        ) {

            setErrorMessage(
                "Gebäude benötigt Adresse."
            );

            return;
        }

        updateBuilding(
            building.id,
            building
        )

            .then(() => {

                setEditingId(null);

                loadData();

            })

            .catch(() => {

                setErrorMessage(
                    "Gebäude konnte nicht gespeichert werden."
                );
            });
    };

    // ─────────────────────────────────────────
    // UPDATE DEPARTMENT
    // ─────────────────────────────────────────

    const handleUpdateDepartment = (
        department: Department
    ) => {

        if (
            !department.name.trim()
        ) {

            setErrorMessage(
                "Abteilung benötigt Namen."
            );

            return;
        }

        updateDepartment(
            department.id,
            department
        )

            .then(() => {

                setEditingId(null);

                loadData();

            })

            .catch(() => {

                setErrorMessage(
                    "Abteilung konnte nicht gespeichert werden."
                );
            });
    };

    // ─────────────────────────────────────────
    // UPDATE ROOM
    // ─────────────────────────────────────────

    const handleUpdateRoom = (
        room: Room
    ) => {

        setErrorMessage("");

        if (
            !room.name.trim()
        ) {

            setErrorMessage(
                "Raum benötigt Namen."
            );

            return;
        }

        if (

            room.roomType === "OFFICE" &&

            (room.minOccupancy ?? 0) < 5

        ) {

            setErrorMessage(
                "OFFICE Räume benötigen mindestens 5 Personen."
            );

            return;
        }

        updateRoom(
            room.id,
            {
                ...room,

                minOccupancy:
                    room.minOccupancy ?? 5
            }
        )

            .then(() => {

                setEditingId(null);

                loadData();

            })

            .catch(() => {

                setErrorMessage(
                    "Raum konnte nicht gespeichert werden."
                );
            });
    };

    // ─────────────────────────────────────────
    // DELETE ROOM
    // ─────────────────────────────────────────

    const handleDeleteRoom = (
        id: number
    ) => {

        deleteRoom(id)

            .then(() => {

                setRooms(

                    prev =>

                        prev.filter(
                            (r) => r.id !== id
                        )
                );

            })

            .catch(() => {

                setErrorMessage(
                    "Raum konnte nicht gelöscht werden."
                );
            });
    };

    const handleDeleteBuilding = (
        id: number
    ) => {

        deleteBuilding(id)

            .then(() => {

                setBuildings(

                    prev =>

                        prev.filter(
                            (b) => b.id !== id
                        )
                );

                setDepartments(

                    prev =>

                        prev.filter(
                            (d) =>
                                d.buildingId !== id
                        )
                );

                setRooms(

                    prev =>

                        prev.filter((r) => {

                            const department =
                                departments.find(
                                    (d) =>
                                        d.id ===
                                        r.departmentId
                                );

                            return (
                                department?.buildingId !==
                                id
                            );
                        })
                );

            })

            .catch(() => {

                setErrorMessage(
                    "Gebäude konnte nicht gelöscht werden."
                );
            });
    };

    const handleDeleteDepartment = (
        id: number
    ) => {

        deleteDepartment(id)

            .then(() => {

                setDepartments(

                    prev =>

                        prev.filter(
                            (d) => d.id !== id
                        )
                );

                setRooms(

                    prev =>

                        prev.filter(
                            (r) =>
                                r.departmentId !== id
                        )
                );

            })

            .catch(() => {

                setErrorMessage(
                    "Abteilung konnte nicht gelöscht werden."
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
                Lade Gebäudestruktur...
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
                Gebäudestruktur
            </h1>

            {/* ERROR */}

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

            {/* CREATE BUILDING */}

            <div
                style={{
                    marginTop: 24,
                    background: "#0f172a",
                    padding: 20,
                    borderRadius: 12
                }}
            >

                <h3>
                    Gebäude erstellen
                </h3>

                <div
                    style={{
                        display: "flex",
                        gap: 12,
                        marginTop: 12
                    }}
                >

                    <input
                        style={inputStyle}
                        placeholder="Gebäudename"
                        value={buildingName}
                        onChange={(e) =>
                            setBuildingName(
                                e.target.value
                            )
                        }
                    />

                    <input
                        style={inputStyle}
                        placeholder="Adresse"
                        value={buildingAddress}
                        onChange={(e) =>
                            setBuildingAddress(
                                e.target.value
                            )
                        }
                    />

                    <button
                        onClick={
                            handleCreateBuilding
                        }
                    >
                        + Gebäude
                    </button>

                </div>

            </div>

            {/* CREATE DEPARTMENT */}

            <div
                style={{
                    marginTop: 20,
                    background: "#0f172a",
                    padding: 20,
                    borderRadius: 12
                }}
            >

                <h3>
                    Abteilung erstellen
                </h3>

                <div
                    style={{
                        display: "flex",
                        gap: 12,
                        marginTop: 12
                    }}
                >

                    <input
                        style={inputStyle}
                        placeholder="Abteilungsname"
                        value={departmentName}
                        onChange={(e) =>
                            setDepartmentName(
                                e.target.value
                            )
                        }
                    />

                    <select
                        style={inputStyle}
                        onChange={(e) =>
                            setDepartmentBuildingId(
                                Number(
                                    e.target.value
                                )
                            )
                        }
                    >

                        <option>
                            Gebäude wählen
                        </option>

                        {buildings.map((b) => (

                            <option
                                key={b.id}
                                value={b.id}
                            >
                                {b.name}
                            </option>

                        ))}

                    </select>

                    <button
                        onClick={
                            handleCreateDepartment
                        }
                    >
                        + Abteilung
                    </button>

                </div>

            </div>

            {/* CREATE ROOM */}

            <div
                style={{
                    marginTop: 20,
                    background: "#0f172a",
                    padding: 20,
                    borderRadius: 12
                }}
            >

                <h3>
                    Raum erstellen
                </h3>

                <div
                    style={{
                        display: "flex",
                        gap: 12,
                        marginTop: 12
                    }}
                >

                    <input
                        style={inputStyle}
                        placeholder="Raumname"
                        value={roomName}
                        onChange={(e) =>
                            setRoomName(
                                e.target.value
                            )
                        }
                    />

                    <select

                        style={inputStyle}

                        value={roomType}

                        onChange={(e) =>

                            setRoomType(
                                e.target.value as
                                    "OFFICE" | "COMMON"
                            )
                        }

                    >

                        <option value="OFFICE">
                            OFFICE
                        </option>

                        <option value="COMMON">
                            COMMON
                        </option>

                    </select>


                    <input

                        style={inputStyle}

                        type="number"

                        min={5}

                        placeholder="Mindestbelegung"

                        value={roomMinOccupancy}

                        onChange={(e) =>

                            setRoomMinOccupancy(
                                Number(e.target.value)
                            )
                        }
                    />

                    <select
                        style={inputStyle}
                        onChange={(e) =>
                            setRoomDepartmentId(
                                Number(
                                    e.target.value
                                )
                            )
                        }
                    >

                        <option>
                            Abteilung wählen
                        </option>

                        {departments.map((d) => (

                            <option
                                key={d.id}
                                value={d.id}
                            >
                                {d.name}
                            </option>

                        ))}

                    </select>

                    <button
                        onClick={
                            handleCreateRoom
                        }
                    >
                        + Raum
                    </button>

                </div>

            </div>

            {/* TREE */}

            <div
                style={{
                    marginTop: 32
                }}
            >

                {buildings.map((building) => (

                    <div
                        key={building.id}
                        style={{
                            background: "#0f172a",
                            padding: 20,
                            borderRadius: 12,
                            marginBottom: 16
                        }}
                    >

                        {/* BUILDING */}

                        <div
                            style={{
                                display: "flex",
                                justifyContent:
                                    "space-between"
                            }}
                        >

                            <div>

                                {editingId === building.id ? (

                                    <div
                                        style={{
                                            display: "flex",
                                            gap: 8
                                        }}
                                    >

                                        <input
                                            style={inputStyle}
                                            value={
                                                building.name
                                            }
                                            onChange={(e) =>

                                                setBuildings(
                                                    buildings.map((b) =>

                                                        b.id === building.id

                                                            ? {
                                                                ...b,
                                                                name:
                                                                e.target.value
                                                            }

                                                            : b
                                                    )
                                                )
                                            }
                                        />

                                        <input
                                            style={inputStyle}
                                            value={
                                                building.address
                                            }
                                            onChange={(e) =>

                                                setBuildings(
                                                    buildings.map((b) =>

                                                        b.id === building.id

                                                            ? {
                                                                ...b,
                                                                address:
                                                                e.target.value
                                                            }

                                                            : b
                                                    )
                                                )
                                            }
                                        />

                                    </div>

                                ) : (

                                    <>

                                        <h2>
                                            🏢 {building.name}
                                        </h2>

                                        <div
                                            style={{
                                                color: "#94a3b8"
                                            }}
                                        >
                                            {building.address}
                                        </div>

                                    </>

                                )}

                            </div>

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
                                            building.id
                                        ) {

                                            handleUpdateBuilding(
                                                building
                                            );

                                        } else {

                                            setEditingId(
                                                building.id
                                            );
                                        }
                                    }}

                                >
                                    {editingId ===
                                    building.id

                                        ? "💾"

                                        : "✏️"}
                                </button>

                                <button

                                    onClick={() =>
                                        handleDeleteBuilding(
                                            building.id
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

                        {/* DEPARTMENTS */}

                        <div
                            style={{
                                marginTop: 20
                            }}
                        >

                            {departments

                                .filter(
                                    (d) =>
                                        d.buildingId ===
                                        building.id
                                )

                                .map((department) => (

                                    <div
                                        key={department.id}
                                        style={{
                                            background: "#1e293b",
                                            padding: 16,
                                            borderRadius: 10,
                                            marginBottom: 12
                                        }}
                                    >

                                        {/* DEPARTMENT */}

                                        <div
                                            style={{
                                                display: "flex",
                                                justifyContent:
                                                    "space-between"
                                            }}
                                        >

                                            {editingId ===
                                            department.id ? (

                                                <input
                                                    style={inputStyle}
                                                    value={
                                                        department.name
                                                    }
                                                    onChange={(e) =>

                                                        setDepartments(
                                                            departments.map((d) =>

                                                                d.id ===
                                                                department.id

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

                                            ) : (

                                                <h4>
                                                    🏬 {department.name}
                                                </h4>

                                            )}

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
                                                            department.id
                                                        ) {

                                                            handleUpdateDepartment(
                                                                department
                                                            );

                                                        } else {

                                                            setEditingId(
                                                                department.id
                                                            );
                                                        }
                                                    }}

                                                >
                                                    {editingId ===
                                                    department.id

                                                        ? "💾"

                                                        : "✏️"}
                                                </button>

                                                <button

                                                    onClick={() =>
                                                        handleDeleteDepartment(
                                                            department.id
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

                                        {/* ROOMS */}

                                        <div
                                            style={{
                                                marginTop: 12
                                            }}
                                        >

                                            {rooms

                                                .filter(
                                                    (r) =>
                                                        r.departmentId ===
                                                        department.id
                                                )

                                                .map((room) => (

                                                    <div

                                                        key={room.id}

                                                        style={{

                                                            background:
                                                                "#334155",

                                                            padding:
                                                                "8px 12px",

                                                            borderRadius: 8,

                                                            marginTop: 8,

                                                            display: "flex",

                                                            justifyContent:
                                                                "space-between",

                                                            alignItems:
                                                                "center"
                                                        }}
                                                    >

                                                        {editingId ===
                                                        room.id ? (

                                                            <div
                                                                style={{
                                                                    display: "flex",
                                                                    gap: 8
                                                                }}
                                                            >

                                                                <input

                                                                    style={
                                                                        inputStyle
                                                                    }

                                                                    value={
                                                                        room.name
                                                                    }

                                                                    onChange={(e) =>

                                                                        setRooms(
                                                                            rooms.map((r) =>

                                                                                r.id ===
                                                                                room.id

                                                                                    ? {
                                                                                        ...r,
                                                                                        name:
                                                                                        e.target.value
                                                                                    }

                                                                                    : r
                                                                            )
                                                                        )
                                                                    }
                                                                />

                                                                <div
                                                                    style={{
                                                                        display: "flex",
                                                                        gap: 8,
                                                                        flexWrap: "wrap"
                                                                    }}
                                                                >

                                                                    <input

                                                                        style={
                                                                            inputStyle
                                                                        }

                                                                        value={
                                                                            room.name
                                                                        }

                                                                        onChange={(e) =>

                                                                            setRooms(
                                                                                rooms.map((r) =>

                                                                                    r.id ===
                                                                                    room.id

                                                                                        ? {
                                                                                            ...r,
                                                                                            name:
                                                                                            e.target.value
                                                                                        }

                                                                                        : r
                                                                                )
                                                                            )
                                                                        }
                                                                    />

                                                                    <select

                                                                        style={inputStyle}

                                                                        value={room.roomType}

                                                                        onChange={(e) =>

                                                                            setRooms(
                                                                                rooms.map((r) =>

                                                                                    r.id ===
                                                                                    room.id

                                                                                        ? {
                                                                                            ...r,

                                                                                            roomType:
                                                                                                e.target.value as
                                                                                                    "OFFICE" | "COMMON"
                                                                                        }

                                                                                        : r
                                                                                )
                                                                            )
                                                                        }

                                                                    >

                                                                        <option value="OFFICE">
                                                                            OFFICE
                                                                        </option>

                                                                        <option value="COMMON">
                                                                            COMMON
                                                                        </option>

                                                                    </select>

                                                                    {/* MIN OCCUPANCY */}

                                                                    <input

                                                                        style={inputStyle}

                                                                        type="number"

                                                                        min={1}

                                                                        value={
                                                                            room.minOccupancy ?? 5
                                                                        }

                                                                        onChange={(e) =>

                                                                            setRooms(
                                                                                rooms.map((r) =>

                                                                                    r.id ===
                                                                                    room.id

                                                                                        ? {
                                                                                            ...r,

                                                                                            minOccupancy:
                                                                                                Number(
                                                                                                    e.target.value
                                                                                                )
                                                                                        }

                                                                                        : r
                                                                                )
                                                                            )
                                                                        }
                                                                    />

                                                                </div>

                                                            </div>

                                                        ) : (

                                                            <div>

                                                                🚪 {room.name}
                                                                {" "}
                                                                ({room.roomType})

                                                            </div>

                                                        )}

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
                                                                        room.id
                                                                    ) {

                                                                        handleUpdateRoom(
                                                                            room
                                                                        );

                                                                    } else {

                                                                        setEditingId(
                                                                            room.id
                                                                        );
                                                                    }
                                                                }}

                                                            >
                                                                {editingId ===
                                                                room.id

                                                                    ? "💾"

                                                                    : "✏️"}
                                                            </button>

                                                            <button

                                                                onClick={() =>
                                                                    handleDeleteRoom(
                                                                        room.id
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



                                    </div>

                                ))}

                        </div>

                    </div>

                ))}

            </div>

        </div>

    );
};

export default BuildingStructureView;