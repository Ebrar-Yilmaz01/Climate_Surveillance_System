import React, {
    useEffect,
    useState
} from "react";

import {

    AdminUser,

    getUsers,

    deleteUser,

    createUser

} from "../../utilities/systemAdminApi";

// ─────────────────────────────────────────────
// COMPONENT
// ─────────────────────────────────────────────

const UserManagementView: React.FC = () => {

    // ─────────────────────────────────────────
    // STATE
    // ─────────────────────────────────────────

    const [users, setUsers] =
        useState<AdminUser[]>([]);

    const [loading, setLoading] =
        useState(true);

    const [creating, setCreating] =
        useState(false);

    // FORM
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

    // ─────────────────────────────────────────
    // LOAD USERS
    // ─────────────────────────────────────────

    const loadUsers = () => {

        getUsers()

            .then((response) => {

                setUsers(
                    response.data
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
    // DELETE USER
    // ─────────────────────────────────────────

    const handleDeleteUser = (
        id: number
    ) => {

        deleteUser(id)

            .then(() => {

                setUsers(

                    users.filter(
                        (u) => u.id !== id
                    )
                );

            })

            .catch((error) => {

                console.error(
                    "Delete failed:",
                    error
                );
            });
    };

    // ─────────────────────────────────────────
    // CREATE USER
    // ─────────────────────────────────────────

    const handleCreateUser = () => {

        if (
            !username ||
            !password ||
            !firstName ||
            !lastName ||
            !email
        ) {

            return;
        }

        setCreating(true);

        createUser({

            username,

            password,

            firstName,

            lastName,

            email

        })

            .then(() => {

                // reset form
                setUsername("");

                setPassword("");

                setFirstName("");

                setLastName("");

                setEmail("");

                // reload users
                loadUsers();

            })

            .catch((error) => {

                console.error(
                    "Create user failed:",
                    error
                );

            })

            .finally(() => {

                setCreating(false);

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

            {/* ───────────────────────────── */}
            {/* CREATE USER */}
            {/* ───────────────────────────── */}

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
                    placeholder="Username"

                    value={username}

                    onChange={(e) =>
                        setUsername(
                            e.target.value
                        )
                    }
                />

                <input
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
                    placeholder="Vorname"

                    value={firstName}

                    onChange={(e) =>
                        setFirstName(
                            e.target.value
                        )
                    }
                />

                <input
                    placeholder="Nachname"

                    value={lastName}

                    onChange={(e) =>
                        setLastName(
                            e.target.value
                        )
                    }
                />

                <input
                    placeholder="Email"

                    value={email}

                    onChange={(e) =>
                        setEmail(
                            e.target.value
                        )
                    }
                />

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

                        cursor: "pointer"
                    }}
                >

                    {creating
                        ? "Erstelle..."
                        : "+ Nutzer erstellen"}

                </button>

            </div>

            {/* ───────────────────────────── */}
            {/* USER LIST */}
            {/* ───────────────────────────── */}

            <div
                style={{
                    marginTop: 24
                }}
            >

                {users.map((user) => (

                    <div

                        key={user.id}

                        style={{

                            display: "grid",

                            gridTemplateColumns:
                                "2fr 1fr 1fr auto",

                            gap: 12,

                            padding: 16,

                            background: "#0f172a",

                            borderRadius: 10,

                            marginBottom: 12,

                            alignItems: "center"
                        }}
                    >

                        {/* NAME */}
                        <span>

                            {user.firstName}
                            {" "}
                            {user.lastName}

                        </span>

                        {/* ROLE */}
                        <span>

                            {user.roles?.join(", ")
                                || "-"}

                        </span>

                        {/* ROOM */}
                        <span>

                            {user.roomId
                                ? `Raum ${user.roomId}`
                                : "-"}

                        </span>

                        {/* DELETE */}
                        <button

                            onClick={() =>
                                handleDeleteUser(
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

                    </div>

                ))}

            </div>

        </div>
    );
};

export default UserManagementView;