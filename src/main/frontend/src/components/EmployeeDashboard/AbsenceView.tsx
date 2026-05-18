import React from "react";

const AbsenceView = () => {
    return (
        <div style={{
            flex: 1,
            padding: 30,
            background: "#020817",
            color: "white"
        }}>
            <h1>Abwesenheiten</h1>

            <div style={{
                marginTop: 20,
                background: "#0f172a",
                padding: 20,
                borderRadius: 10
            }}>
                <h3>Neue Abwesenheit</h3>
                <input type="date" />
                <button style={{ marginLeft: 10 }}>Speichern</button>
            </div>

            <div style={{ marginTop: 20 }}>
                <h3>Meine Abwesenheiten</h3>
                <p>12.03 – Urlaub</p>
            </div>
        </div>
    );
};

export default AbsenceView;