import React, {
    useState
} from "react";

import NavbarComponent from "../components/NavbarComponent";

import { FooterComponent } from "../components/FooterComponent";

import SystemAdminSidebar from "../components/SystemAdmin/SystemAdminSidebar";

import UserManagementView from "../components/SystemAdmin/UserManagementView";

import BuildingStructureView from "../components/SystemAdmin/BuildingStructureView";

import DeviceManagementView from "../components/SystemAdmin/DeviceManagementView";

// ─────────────────────────────────────────────
// VIEW TYPE
// ─────────────────────────────────────────────

type View =
    | "users"
    | "buildings"
    | "devices";

// ─────────────────────────────────────────────
// COMPONENT
// ─────────────────────────────────────────────

const SystemAdminDashboard: React.FC = () => {

    // ─────────────────────────────────────────
    // STATE
    // ─────────────────────────────────────────

    const [view, setView] =
        useState<View>("users");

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
                <SystemAdminSidebar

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

                    {/* USERS */}
                    {view === "users" && (

                        <UserManagementView />

                    )}

                    {/* BUILDINGS */}
                    {view === "buildings" && (

                        <BuildingStructureView />

                    )}

                    {/* DEVICES */}
                    {view === "devices" && (

                        <DeviceManagementView />

                    )}

                </div>

            </div>

            {/* FOOTER */}
            <FooterComponent />

        </div>
    );
};

export default SystemAdminDashboard;