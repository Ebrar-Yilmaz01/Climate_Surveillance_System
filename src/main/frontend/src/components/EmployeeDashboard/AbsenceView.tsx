import React, {
    useEffect,
    useState
} from "react";

import {

    EmployeeAbsence,

    getOwnAbsences,

    createAbsence,

    deleteAbsence

} from "../../utilities/employeeApi";

// ─────────────────────────────────────────────
// COMPONENT
// ─────────────────────────────────────────────

const AbsenceView: React.FC = () => {

    // ─────────────────────────────────────────
    // STATE
    // ─────────────────────────────────────────

    const [absences, setAbsences] =
        useState<EmployeeAbsence[]>([]);

    const [loading, setLoading] =
        useState(true);

    const [privacyMode, setPrivacyMode] =
        useState(false);

    const [errorMessage, setErrorMessage] =
        useState("");

    const [successMessage, setSuccessMessage] =
        useState("");

    const [startDate, setStartDate] =
        useState("");

    const [endDate, setEndDate] =
        useState("");

    const [type, setType] =
        useState("VACATION");

    // ─────────────────────────────────────────
    // LOAD ABSENCES
    // ─────────────────────────────────────────

    const loadAbsences = async () => {

        try {

            const response =
                await getOwnAbsences();

            setAbsences(
                response.data
            );

        } catch (error: any) {

            console.error(
                "Loading absences failed:",
                error
            );

            if (
                error.response?.status === 422
            ) {

                setPrivacyMode(true);
            }

        } finally {

            setLoading(false);
        }
    };

    // ─────────────────────────────────────────
    // INITIAL LOAD
    // ─────────────────────────────────────────

    useEffect(() => {

        loadAbsences();

    }, []);

    // ─────────────────────────────────────────
    // CREATE ABSENCE
    // ─────────────────────────────────────────

    const handleCreateAbsence =
        async () => {

            setErrorMessage("");
            setSuccessMessage("");

            if (
                !startDate ||
                !endDate
            ) {

                setErrorMessage(
                    "Please choose a start and end date."
                );

                return;
            }

            if (
                startDate > endDate
            ) {

                setErrorMessage(
                    "End date has to be after start date."
                );

                return;
            }

            try {

                await createAbsence({

                    startDate:
                        `${startDate}T08:00:00`,

                    endDate:
                        `${endDate}T17:00:00`,

                    type
                });

                setSuccessMessage(
                    "Absence saved."
                );

                setStartDate("");
                setEndDate("");

                await loadAbsences();

            } catch (error: any) {

                console.error(
                    "Creating absence failed:",
                    error
                );

                if (
                    error.response?.status === 422
                ) {

                    setPrivacyMode(true);

                    return;
                }

                if (
                    error.response?.status === 400
                ) {

                    setErrorMessage(

                        error.response.data?.message ||

                        "Invalid absence."
                    );

                } else {

                    setErrorMessage(
                        "Absence couldnt be saved."
                    );
                }
            }
        };

    // ─────────────────────────────────────────
    // DELETE ABSENCE
    // ─────────────────────────────────────────

    const removeAbsenceFromState = (
        id: number
    ) => {

        setAbsences((prev) =>
            prev.filter(
                (absence) =>
                    absence.id !== id
            )
        );
    };

    const handleDeleteAbsence =
        async (
            id: number
        ) => {

            try {

                await deleteAbsence(id);

                removeAbsenceFromState(id);

            } catch (error: any) {

                if (
                    error.response?.status === 422
                ) {

                    setPrivacyMode(true);

                    return;
                }

                setErrorMessage(
                    "Absence couldnt be deleted."
                );
            }
        };

    // ─────────────────────────────────────────
    // LOADING
    // ─────────────────────────────────────────

    if (loading) {

        return (

            <div
                style={{
                    flex: 1,
                    padding: 30,
                    background: "#020817",
                    color: "white"
                }}
            >
                Loading absences...
            </div>
        );
    }

    // ─────────────────────────────────────────
    // PRIVACY MODE
    // ─────────────────────────────────────────

    if (privacyMode) {

        return (

            <div
                style={{
                    flex: 1,
                    padding: 30,
                    background: "#020817",
                    color: "white"
                }}
            >

                <h1>
                    Absences
                </h1>

                <div
                    style={{
                        marginTop: 20,
                        background: "#0f172a",
                        padding: 20,
                        borderRadius: 12,
                        color: "#f59e0b"
                    }}
                >
                    Room is currently in privacy mode.
                    Absence management is temporarily unavailable.
                </div>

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
                color: "white"
            }}
        >

            <h1>
                Absences
            </h1>

            {/* CREATE */}

            <div
                style={{
                    marginTop: 20,
                    background: "#0f172a",
                    padding: 20,
                    borderRadius: 12
                }}
            >

                <h3>
                    New Absence
                </h3>

                <h4
                    style={{
                        display: "flex",
                        gap: 95
                    }}
                >
                    <span>
                        Beginning
                    </span>

                    <span>
                        End
                    </span>
                </h4>

                <div
                    style={{
                        display: "flex",
                        gap: 12,
                        marginTop: 16,
                        flexWrap: "wrap"
                    }}
                >

                    {/* START */}

                    <input

                        type="date"

                        value={startDate}

                        onChange={(e) =>
                            setStartDate(
                                e.target.value
                            )
                        }

                        style={{
                            padding: 10,
                            borderRadius: 8,
                            border: "1px solid #334155",
                            background: "#1e293b",
                            color: "#fff"
                        }}
                    />

                    {/* END */}

                    <input

                        type="date"

                        value={endDate}

                        onChange={(e) =>
                            setEndDate(
                                e.target.value
                            )
                        }

                        style={{
                            padding: 10,
                            borderRadius: 8,
                            border: "1px solid #334155",
                            background: "#1e293b",
                            color: "#fff"
                        }}
                    />

                    {/* TYPE */}

                    <select

                        value={type}

                        onChange={(e) =>
                            setType(
                                e.target.value
                            )
                        }

                        style={{
                            padding: 10,
                            borderRadius: 8,
                            border: "1px solid #334155",
                            background: "#1e293b",
                            color: "#fff"
                        }}
                    >

                        <option value="VACATION">
                            Vacation
                        </option>

                        <option value="SICK_LEAVE">
                            Illness
                        </option>

                        <option value="PARENTAL_LEAVE">
                            Parental Leave
                        </option>

                        <option value="OTHER">
                            Other
                        </option>

                    </select>

                    {/* BUTTON */}

                    <button

                        onClick={
                            handleCreateAbsence
                        }

                        style={{
                            padding: "10px 16px",
                            borderRadius: 8,
                            border: "none",
                            background: "#2563eb",
                            color: "#fff",
                            cursor: "pointer"
                        }}
                    >
                        Save
                    </button>

                </div>

                {/* ERROR */}

                {errorMessage && (

                    <div
                        style={{
                            color: "#ef4444",
                            marginTop: 14
                        }}
                    >
                        {errorMessage}
                    </div>

                )}

                {/* SUCCESS */}

                {successMessage && (

                    <div
                        style={{
                            color: "#22c55e",
                            marginTop: 14
                        }}
                    >
                        {successMessage}
                    </div>

                )}

            </div>

            {/* LIST */}

            <div
                style={{
                    marginTop: 30
                }}
            >

                <h3>
                    My Absences
                </h3>

                {absences.length === 0 && (

                    <div
                        style={{
                            marginTop: 16,
                            color: "#94a3b8"
                        }}
                    >
                        No absences available.
                    </div>

                )}

                {absences.map((absence) => (

                    <div

                        key={absence.id}

                        style={{

                            background: "#0f172a",

                            marginTop: 12,

                            padding: 16,

                            borderRadius: 10,

                            display: "flex",

                            justifyContent:
                                "space-between",

                            alignItems: "center"
                        }}
                    >

                        <div>

                            <div
                                style={{
                                    fontWeight: 600
                                }}
                            >
                                {absence.type}
                            </div>

                            <div
                                style={{
                                    marginTop: 4,
                                    color: "#94a3b8",
                                    fontSize: 14
                                }}
                            >

                                {new Date(
                                    absence.startDate
                                ).toLocaleDateString()}

                                {" - "}

                                {new Date(
                                    absence.endDate
                                ).toLocaleDateString()}

                            </div>

                        </div>

                        <button

                            onClick={() =>
                                handleDeleteAbsence(
                                    absence.id
                                )
                            }

                            style={{
                                border: "none",
                                background: "transparent",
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

export default AbsenceView;