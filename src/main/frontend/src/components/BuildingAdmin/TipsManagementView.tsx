import React, {
    useEffect,
    useState
} from "react";

import {

    Tip,

    getTips,

    createTip,

    deleteTip

} from "../../utilities/buildingAdminApi";

// ─────────────────────────────────────────────
// COMPONENT
// ─────────────────────────────────────────────

const TipsManagementView: React.FC = () => {

    // ─────────────────────────────────────────
    // STATE
    // ─────────────────────────────────────────

    const [tips, setTips] =
        useState<Tip[]>([]);

    const [loading, setLoading] =
        useState(true);

    const [creating, setCreating] =
        useState(false);

    // FORM
    const [measurementType, setMeasurementType] =
        useState("");

    const [condition, setCondition] =
        useState("");

    const [message, setMessage] =
        useState("");

    // ─────────────────────────────────────────
    // LOAD TIPS
    // ─────────────────────────────────────────

    const loadTips = () => {

        getTips()

            .then((response) => {

                setTips(
                    response.data
                );

            })

            .catch((error) => {

                console.error(
                    "Loading tips failed:",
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

        loadTips();

    }, []);

    // ─────────────────────────────────────────
    // CREATE TIP
    // ─────────────────────────────────────────

    const handleCreateTip = () => {

        if (
            !measurementType ||
            !condition ||
            !message
        ) {

            return;
        }

        setCreating(true);

        createTip({

            measurementType,

            condition,

            message

        })

            .then(() => {

                setMeasurementType("");

                setCondition("");

                setMessage("");

                loadTips();

            })

            .catch((error) => {

                console.error(
                    "Creating tip failed:",
                    error
                );

            })

            .finally(() => {

                setCreating(false);

            });
    };

    // ─────────────────────────────────────────
    // DELETE TIP
    // ─────────────────────────────────────────

    const handleDeleteTip = (
        id: number
    ) => {

        deleteTip(id)

            .then(() => {

                setTips(

                    tips.filter(

                        (t) => t.id !== id
                    )
                );

            })

            .catch((error) => {

                console.error(
                    "Delete tip failed:",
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
                Lade Tipps...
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
                Empfehlungstipps
            </h1>

            {/* CREATE */}
            <div
                style={{
                    marginTop: 24,

                    background: "#0f172a",

                    padding: 20,

                    borderRadius: 12,

                    display: "grid",

                    gap: 12,

                    maxWidth: 600
                }}
            >

                <select

                    value={measurementType}

                    onChange={(e) =>
                        setMeasurementType(
                            e.target.value
                        )
                    }

                    style={{
                        padding: 10,
                        borderRadius: 8,
                        background: "#1e293b",
                        color: "#fff",
                        border: "1px solid #334155"
                    }}
                >

                    <option value="">
                        Select Measurement
                    </option>

                    <option value="TEMPERATURE">
                        TEMPERATURE
                    </option>

                    <option value="HUMIDITY">
                        HUMIDITY
                    </option>

                    <option value="AIR_QUALITY">
                        AIR_QUALITY
                    </option>

                </select>

                <select

                    value={condition}

                    onChange={(e) =>
                        setCondition(
                            e.target.value
                        )
                    }

                    style={{
                        padding: 10,
                        borderRadius: 8,
                        background: "#1e293b",
                        color: "#fff",
                        border: "1px solid #334155"
                    }}
                >

                    <option value="">
                        Select Condition
                    </option>

                    <option value="TOO_HIGH">
                        TOO_HIGH
                    </option>

                    <option value="TOO_LOW">
                        TOO_LOW
                    </option>

                </select>

                <textarea

                    placeholder="Recommendation text"

                    value={message}

                    onChange={(e) =>
                        setMessage(
                            e.target.value
                        )
                    }

                    rows={4}
                />

                <button

                    onClick={
                        handleCreateTip
                    }

                    disabled={creating}

                    style={{

                        padding: "10px 16px",

                        border: "none",

                        borderRadius: 8,

                        background: "#22c55e",

                        color: "#fff",

                        cursor: "pointer"
                    }}
                >

                    {creating
                        ? "Creating..."
                        : "+ Tipp create"}

                </button>

            </div>

            {/* TIP LIST */}
            <div
                style={{
                    marginTop: 32
                }}
            >

                {tips.map((tip) => (

                    <div

                        key={tip.id}

                        style={{

                            background: "#0f172a",

                            padding: 20,

                            borderRadius: 12,

                            marginBottom: 16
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

                            <div>

                                <h3>
                                    {tip.measurementType}
                                </h3>

                                <div
                                    style={{
                                        color: "#94a3b8",

                                        fontSize: 13
                                    }}
                                >
                                    {tip.condition}
                                </div>

                            </div>

                            <button

                                onClick={() =>
                                    handleDeleteTip(
                                        tip.id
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

                        {/* MESSAGE */}
                        <div
                            style={{
                                marginTop: 14,

                                lineHeight: 1.7,

                                color: "#e2e8f0"
                            }}
                        >
                            {tip.message}
                        </div>

                    </div>

                ))}

            </div>

        </div>
    );
};

export default TipsManagementView;