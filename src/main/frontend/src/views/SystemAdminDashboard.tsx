import React, { useState } from "react";
import NavbarComponent from "../components/NavbarComponent";
import { FooterComponent } from "../components/FooterComponent";

import SystemAdminSidebar from "../components/SystemAdmin/SystemAdminSidebar";
import UserManagementView from "../components/SystemAdmin/UserManagementView";
import BuildingStructureView from "../components/SystemAdmin/BuildingStructureView";
import DeviceManagementView from "../components/SystemAdmin/DeviceManagementView";

type View = "users" | "buildings" | "devices";

const SystemAdminDashboard: React.FC = () => {
    const [view, setView] = useState<View>("users");

    return (
        <div style={{ display: "flex", flexDirection: "column", minHeight: "100vh" }}>
            <NavbarComponent />

            <div style={{ display: "flex", flex: 1 }}>
                <SystemAdminSidebar view={view} onSelect={setView} />

                {view === "users" && <UserManagementView />}
                {view === "buildings" && <BuildingStructureView />}
                {view === "devices" && <DeviceManagementView />}
            </div>

            <FooterComponent />
        </div>
    );
};

export default SystemAdminDashboard;