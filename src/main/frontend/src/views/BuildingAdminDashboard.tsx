import React, {
    useState
} from "react";

import NavbarComponent from "../components/NavbarComponent";

import { FooterComponent } from "../components/FooterComponent";

import BuildingAdminSidebar from "../components/BuildingAdmin/BuildingSidebar";

import RoomDataView from "../components/BuildingAdmin/RoomDataView";

import ThresholdConfigView from "../components/BuildingAdmin/ThresholdConfigView";

import TipsManagementView from "../components/BuildingAdmin/TipsManagementView";

// ─────────────────────────────────────────────
// VIEW TYPE
// ─────────────────────────────────────────────

type View =
    | "rooms"
    | "thresholds"
    | "tips";

// ─────────────────────────────────────────────
// COMPONENT
// ─────────────────────────────────────────────

const BuildingAdminDashboard: React.FC = () => {

    // ─────────────────────────────────────────
    // STATE
    // ─────────────────────────────────────────

    const [view, setView] =
        useState<View>("rooms");

    // ─────────────────────────────────────────
    // RENDER
    // ─────────────────────────────────────────

    return (

        <div
            style={{
                display: "flex",

                flexDirection: "column",

                minHeight: "100vh",

                background: "#020817"
            }}
        >

            {/* NAVBAR */}
            <NavbarComponent />

            {/* MAIN */}
            <div
                style={{
                    display: "flex",

                    flex: 1
                }}
            >

                {/* SIDEBAR */}
                <BuildingAdminSidebar

                    view={view}

                    onSelect={setView}

                />

                {/* CONTENT */}
                <div
                    style={{
                        flex: 1,

                        overflow: "auto"
                    }}
                >

                    {/* ROOM DATA */}
                    {view === "rooms" && (

                        <RoomDataView />

                    )}

                    {/* THRESHOLDS */}
                    {view === "thresholds" && (

                        <ThresholdConfigView />

                    )}

                    {/* TIPS */}
                    {view === "tips" && (

                        <TipsManagementView />

                    )}

                </div>

            </div>

            {/* FOOTER */}
            <FooterComponent />

        </div>
    );
};

export default BuildingAdminDashboard;