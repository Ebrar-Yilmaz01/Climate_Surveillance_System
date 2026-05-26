import React, {
    useEffect,
    useState
} from "react";

import {

    AdminUser,

    getUsers,

    deleteUser,

    createUser,

    updateUser,

    updateUserRoles,

    assignRoom,

    getRooms,

    Room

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

    outline: "none",

    width: "100%"
};

// ─────────────────────────────────────────────
// COMPONENT
// ─────────────────────────────────────────────

const UserManagementView: React.FC = () => {

    // ─────────────────────────────────────────
    // STATE
    // ─────────────────────────────────────────

    const [users, setUsers] =
        useState<AdminUser[]>([]);

    const [rooms, setRooms] =
        useState<Room[]>([]);

    const [loading, setLoading] =
        useState(true);

    const [creating, setCreating] =
        useState(false);

    const [editingUserId, setEditingUserId] =
        useState<number | null>(null);

    const [errorMessage, setErrorMessage] =
        useState("");

    const [, setEditErrorMessage] =
        useState("");

    // ─────────────────────────────────────────
    // CREATE FORM
    // ─────────────────────────────────────────

    const [username, setUsername] =
        useState("");

    const [password, setPassword] =
        useState("");

    const [firstName, setFirstName] =
        useState("");

    const [lastName, setLastName] =
        useState("");

    const [email, setEmail] =
        useState("");

    const [roles, setRoles] =
        useState<string[]>([]);

    const [roomId, setRoomId] =
        useState<number | null>(null);

    // ─────────────────────────────────────────
    // LOAD USERS
    // ─────────────────────────────────────────

    const loadUsers = () => {

        Promise.all<any>([

            getUsers(),

            getRooms()

        ])

            .then(([usersRes, roomsRes]) => {

                setUsers(
                    usersRes.data
                );

                setRooms(
                    roomsRes.data
                );

            })

            .catch((error) => {

                console.error(
                    "Failed loading users:",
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

        loadUsers();

    }, []);

    // ─────────────────────────────────────────
    // DISABLE USER
    // ─────────────────────────────────────────

    const disableUserInState = (
        id: number
    ) => {

        setUsers((prev) =>

            prev.map((user) =>

                user.id === id

                    ? {
                        ...user,
                        enabled: false
                    }

                    : user
            )
        );
    };

    const handleDisableUser =
        async (
            id: number
        ) => {

            try {

                await deleteUser(id);

                disableUserInState(id);

            } catch (error) {

                console.error(
                    "Disable failed:",
                    error
                );
            }
        };

    // ─────────────────────────────────────────
    // ENABLE USER
    // ─────────────────────────────────────────

    const enableUserInState = (
        userId: number
    ) => {

        setUsers((prev) =>

            prev.map((user) =>

                user.id === userId

                    ? {
                        ...user,
                        enabled: true
                    }

                    : user
            )
        );
    };

    const handleEnableUser =
        async (
            user: AdminUser
        ) => {

            try {

                await updateUser(

                    user.id,

                    {
                        enabled: true
                    }
                );

                enableUserInState(
                    user.id
                );

            } catch (error) {

                console.error(
                    "Enable failed:",
                    error
                );
            }
        };

    // ─────────────────────────────────────────
    // CREATE USER
    // ─────────────────────────────────────────

    const handleCreateUser = () => {

        setErrorMessage("");

        if (
            !username.trim() ||
            !password.trim() ||
            !firstName.trim() ||
            !lastName.trim() ||
            !email.trim()
        ) {

            setErrorMessage(
                "Bitte alle Felder ausfüllen."
            );

            return;
        }

        if (!email.includes("@")) {

            setErrorMessage(
                "Ungültige Email-Adresse."
            );

            return;
        }

        if (password.length < 6) {

            setErrorMessage(
                "Passwort muss mindestens 6 Zeichen haben."
            );

            return;
        }

        setCreating(true);

        createUser({

            username,

            password,

            firstName,

            lastName,

            email,

            roles

        })

            .then((response) => {

                if (roomId) {

                    return assignRoom(
                        response.data.id,
                        roomId
                    );
                }
            })

            .then(() => {

                setUsername("");

                setPassword("");

                setFirstName("");

                setLastName("");

                setEmail("");

                setRoles([]);

                setRoomId(null);

                setErrorMessage("");

                loadUsers();

            })

            .catch((error) => {

                console.error(
                    "Create user failed:",
                    error
                );

                if (
                    error.response?.status === 409
                ) {

                    setErrorMessage(
                        "Username existiert bereits."
                    );

                } else {

                    setErrorMessage(
                        "Benutzer konnte nicht erstellt werden."
                    );
                }

            })

            .finally(() => {

                setCreating(false);

            });
    };

    // ─────────────────────────────────────────
    // UPDATE USER
    // ─────────────────────────────────────────

    const handleUpdateUser = (
        user: AdminUser
    ) => {

        setEditErrorMessage("");

        if (
            !user.username?.trim() ||
            !user.firstName?.trim() ||
            !user.lastName?.trim() ||
            !user.email?.trim()
        ) {

            setEditErrorMessage(
                "Alle Felder müssen ausgefüllt sein."
            );

            return;
        }

        if (!user.email.includes("@")) {

            setEditErrorMessage(
                "Ungültige Email-Adresse."
            );

            return;
        }

        updateUser(

            user.id,

            {

                username: user.username,

                password: user.password,

                firstName: user.firstName,

                lastName: user.lastName,

                email: user.email,

                enabled: user.enabled
            }

        )

            .then(() => {

                return updateUserRoles(
                    user.id,
                    user.roles
                );

            })

            .then(() => {

                return assignRoom(
                    user.id,
                    user.roomId
                );

            })

            .then(() => {

                setEditingUserId(null);

                loadUsers();

            })

            .catch((error) => {

                console.error(
                    "Update failed:",
                    error
                );

                setEditErrorMessage(
                    "Benutzer konnte nicht gespeichert werden."
                );
            });
    };

    // ─────────────────────────────────────────
    // UPDATE LOCAL FIELD
    // ─────────────────────────────────────────

    const updateField = (

        id: number,

        field: keyof AdminUser,

        value: any

    ) => {

        setUsers(

            users.map((u) =>

                u.id === id

                    ? {
                        ...u,
                        [field]: value
                    }

                    : u
            )
        );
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
                Lade Nutzer...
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
                Userverwaltung
            </h1>

            {/* CREATE USER */}

            <div
                style={{

                    marginTop: 24,

                    padding: 20,

                    background: "#0f172a",

                    borderRadius: 12,

                    display: "grid",

                    gridTemplateColumns:
                        "1fr 1fr",

                    gap: 12
                }}
            >

                <input
                    style={inputStyle}
                    placeholder="Username"
                    value={username}
                    onChange={(e) =>
                        setUsername(
                            e.target.value
                        )
                    }
                />

                <input
                    style={inputStyle}
                    type="password"
                    placeholder="Passwort"
                    value={password}
                    onChange={(e) =>
                        setPassword(
                            e.target.value
                        )
                    }
                />

                <input
                    style={inputStyle}
                    placeholder="Vorname"
                    value={firstName}
                    onChange={(e) =>
                        setFirstName(
                            e.target.value
                        )
                    }
                />

                <input
                    style={inputStyle}
                    placeholder="Nachname"
                    value={lastName}
                    onChange={(e) =>
                        setLastName(
                            e.target.value
                        )
                    }
                />

                <input
                    style={inputStyle}
                    placeholder="Email"
                    value={email}
                    onChange={(e) =>
                        setEmail(
                            e.target.value
                        )
                    }
                />

                {/* ROOM */}

                <select

                    style={inputStyle}

                    value={roomId ?? ""}

                    onChange={(e) =>

                        setRoomId(

                            e.target.value
                                ? Number(e.target.value)
                                : null
                        )
                    }

                >

                    <option value="">
                        Raum auswählen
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

                {/* ROLES */}

                <div
                    style={{
                        display: "flex",
                        flexDirection: "column",
                        gap: 8
                    }}
                >

                    {[
                        "EMPLOYEE",
                        "DEPARTMENT_HEAD",
                        "BUILDING_ADMIN",
                        "SYSTEM_ADMIN",
                        "MANAGEMENT"
                    ].map((role) => (

                        <label
                            key={role}
                            style={{
                                display: "flex",
                                alignItems: "center",
                                gap: 8
                            }}
                        >

                            <input

                                type="checkbox"

                                checked={
                                    roles.includes(role)
                                }

                                onChange={(e) => {

                                    if (e.target.checked) {

                                        setRoles([
                                            ...roles,
                                            role
                                        ]);

                                    } else {

                                        setRoles(

                                            roles.filter(
                                                (r) => r !== role
                                            )
                                        );
                                    }
                                }}
                            />

                            {role}

                        </label>

                    ))}

                </div>

                {errorMessage && (

                    <div
                        style={{
                            color: "#ef4444",
                            fontSize: 14
                        }}
                    >
                        {errorMessage}
                    </div>

                )}

                <button

                    onClick={
                        handleCreateUser
                    }

                    disabled={creating}

                    style={{
                        background: "#22c55e",

                        border: "none",

                        borderRadius: 8,

                        color: "#fff",

                        cursor: "pointer",

                        padding: 12
                    }}
                >

                    {creating
                        ? "Erstelle..."
                        : "+ Nutzer erstellen"}

                </button>

            </div>

            {/* USER LIST */}

            <div
                style={{
                    marginTop: 24
                }}
            >

                {users.map((user) => {

                    const editing =
                        editingUserId ===
                        user.id;

                    return (

                        <div

                            key={user.id}

                            style={{

                                display: "grid",

                                gridTemplateColumns:
                                    "1fr 1fr 2fr 2fr 2fr 2fr auto auto",

                                gap: 12,

                                padding: 16,

                                background:
                                    user.enabled
                                        ? "#0f172a"
                                        : "#3f3f46",

                                opacity:
                                    user.enabled
                                        ? 1
                                        : 0.6,

                                borderRadius: 10,

                                marginBottom: 12,

                                alignItems: "center"
                            }}
                        >

                            {editing ? (

                                <input

                                    style={inputStyle}

                                    value={
                                        user.username
                                    }

                                    onChange={(e) =>
                                        updateField(

                                            user.id,

                                            "username",

                                            e.target.value
                                        )
                                    }
                                />

                            ) : (

                                <span>
                                    {user.username}
                                </span>

                            )}

                            {editing ? (

                                <input

                                    style={inputStyle}

                                    type="password"

                                    placeholder="Neues Passwort"

                                    value={
                                        user.password || ""
                                    }

                                    onChange={(e) =>
                                        updateField(

                                            user.id,

                                            "password",

                                            e.target.value
                                        )
                                    }
                                />

                            ) : (

                                <span>
                                    ••••••••
                                </span>

                            )}

                            {editing ? (

                                <div
                                    style={{
                                        display: "flex",
                                        gap: 8
                                    }}
                                >

                                    <input

                                        style={inputStyle}

                                        value={
                                            user.firstName
                                        }

                                        onChange={(e) =>
                                            updateField(

                                                user.id,

                                                "firstName",

                                                e.target.value
                                            )
                                        }
                                    />

                                    <input

                                        style={inputStyle}

                                        value={
                                            user.lastName
                                        }

                                        onChange={(e) =>
                                            updateField(

                                                user.id,

                                                "lastName",

                                                e.target.value
                                            )
                                        }
                                    />

                                </div>

                            ) : (

                                <span>
                                    {user.firstName}
                                    {" "}
                                    {user.lastName}
                                </span>

                            )}

                            {editing ? (

                                <input

                                    style={inputStyle}

                                    value={
                                        user.email
                                    }

                                    onChange={(e) =>
                                        updateField(

                                            user.id,

                                            "email",

                                            e.target.value
                                        )
                                    }
                                />

                            ) : (

                                <span>
                                    {user.email}
                                </span>

                            )}

                            {/* ROOM */}

                            {editing ? (

                                <select

                                    style={inputStyle}

                                    value={user.roomId ?? ""}

                                    onChange={(e) =>

                                        updateField(

                                            user.id,

                                            "roomId",

                                            e.target.value
                                                ? Number(e.target.value)
                                                : null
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

                            ) : (

                                <span>

                                    {

                                        rooms.find(
                                            r =>
                                                r.id ===
                                                user.roomId
                                        )?.name || "-"

                                    }

                                </span>

                            )}

                            {/* ROLES */}

                            {editing ? (

                                <div
                                    style={{
                                        display: "flex",
                                        flexDirection: "column",
                                        gap: 6
                                    }}
                                >

                                    {[
                                        "EMPLOYEE",
                                        "DEPARTMENT_HEAD",
                                        "BUILDING_ADMIN",
                                        "SYSTEM_ADMIN",
                                        "MANAGEMENT"
                                    ].map((role) => (

                                        <label
                                            key={role}
                                            style={{
                                                display: "flex",
                                                alignItems: "center",
                                                gap: 6
                                            }}
                                        >

                                            <input

                                                type="checkbox"

                                                checked={
                                                    user.roles.includes(role)
                                                }

                                                onChange={(e) => {

                                                    let updatedRoles;

                                                    if (e.target.checked) {

                                                        updatedRoles = [
                                                            ...user.roles,
                                                            role
                                                        ];

                                                    } else {

                                                        updatedRoles =

                                                            user.roles.filter(
                                                                (r) => r !== role
                                                            );
                                                    }

                                                    updateField(

                                                        user.id,

                                                        "roles",

                                                        updatedRoles
                                                    );
                                                }}
                                            />

                                            {role}

                                        </label>

                                    ))}

                                </div>

                            ) : (

                                <span>
                                    {
                                        user.roles?.join(", ")
                                    }
                                </span>

                            )}

                            <button

                                onClick={() => {

                                    if (editing) {

                                        handleUpdateUser(
                                            user
                                        );

                                    } else {

                                        setEditingUserId(
                                            user.id
                                        );
                                    }
                                }}

                                style={{
                                    background: "none",

                                    border: "none",

                                    color: "#3b82f6",

                                    cursor: "pointer",

                                    fontSize: 18
                                }}
                            >

                                {editing
                                    ? "💾"
                                    : "✏️"}

                            </button>

                            {user.enabled ? (

                                <button

                                    onClick={() =>
                                        handleDisableUser(
                                            user.id
                                        )
                                    }

                                    style={{
                                        background: "none",

                                        border: "none",

                                        color: "#ef4444",

                                        cursor: "pointer",

                                        fontSize: 18
                                    }}
                                >
                                    ✕
                                </button>

                            ) : (

                                <button

                                    onClick={() =>
                                        handleEnableUser(
                                            user
                                        )
                                    }

                                    style={{
                                        background: "none",

                                        border: "none",

                                        color: "#22c55e",

                                        cursor: "pointer",

                                        fontSize: 18
                                    }}
                                >
                                    ✔
                                </button>

                            )}

                        </div>
                    );
                })}

            </div>

        </div>
    );
};

export default UserManagementView;