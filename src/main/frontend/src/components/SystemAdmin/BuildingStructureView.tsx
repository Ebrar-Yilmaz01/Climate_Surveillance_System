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

    createRoom

} from "../../utilities/systemAdminApi";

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

    // FORMS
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

    const [roomDepartmentId, setRoomDepartmentId] =
        useState<number | null>(null);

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

                setBuildings(
                    buildingRes.data
                );

                setDepartments(
                    departmentRes.data
                );

                setRooms(
                    roomRes.data
                );

            })

            .catch((error) => {

                console.error(
                    "Loading building structure failed:",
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

        if (!buildingName || !buildingAddress) {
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

                console.error(
                    "Create building failed:",
                    error
                );

            });
    };

    // ─────────────────────────────────────────
    // CREATE DEPARTMENT
    // ─────────────────────────────────────────

    const handleCreateDepartment = () => {

        if (
            !departmentName ||
            !departmentBuildingId
        ) {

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

                console.error(
                    "Create department failed:",
                    error
                );

            });
    };

    // ─────────────────────────────────────────
    // CREATE ROOM
    // ─────────────────────────────────────────

    const handleCreateRoom = () => {

        if (
            !roomName ||
            !roomDepartmentId
        ) {

            return;
        }

        createRoom({

            name: roomName,

            departmentId:
            roomDepartmentId,

            roomType: "OFFICE",

            floor: 1,

            minOccupancy: 1

        })

            .then(() => {

                setRoomName("");

                loadData();

            })

            .catch((error) => {

                console.error(
                    "Create room failed:",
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

            {/* ───────────────────────────── */}
            {/* CREATE BUILDING */}
            {/* ───────────────────────────── */}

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
                        placeholder="Gebäudename"

                        value={buildingName}

                        onChange={(e) =>
                            setBuildingName(
                                e.target.value
                            )
                        }
                    />

                    <input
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

            {/* ───────────────────────────── */}
            {/* CREATE DEPARTMENT */}
            {/* ───────────────────────────── */}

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
                        placeholder="Abteilungsname"

                        value={departmentName}

                        onChange={(e) =>
                            setDepartmentName(
                                e.target.value
                            )
                        }
                    />

                    <select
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

            {/* ───────────────────────────── */}
            {/* CREATE ROOM */}
            {/* ───────────────────────────── */}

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
                        placeholder="Raumname"

                        value={roomName}

                        onChange={(e) =>
                            setRoomName(
                                e.target.value
                            )
                        }
                    />

                    <select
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

            {/* ───────────────────────────── */}
            {/* BUILDING TREE */}
            {/* ───────────────────────────── */}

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

                        <h2>
                            🏢 {building.name}
                        </h2>

                        <div
                            style={{
                                color: "#94a3b8",
                                marginTop: 4
                            }}
                        >
                            {building.address}
                        </div>

                        {/* Departments */}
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

                                        <h4>
                                            🏬 {department.name}
                                        </h4>

                                        {/* Rooms */}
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
                                                            background: "#334155",

                                                            padding: "8px 12px",

                                                            borderRadius: 8,

                                                            marginTop: 8
                                                        }}
                                                    >

                                                        🚪 {room.name}
                                                        {" "}
                                                        ({room.roomType})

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