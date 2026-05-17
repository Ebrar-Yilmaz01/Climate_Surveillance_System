import React, { useState } from "react";
import NavbarComponent from "../components/NavbarComponent";
import { FooterComponent } from "../components/FooterComponent";

import BuildingSidebar from "../components/BuildingAdmin/BuildingSidebar";
import RoomDataView from "../components/BuildingAdmin/RoomDataView";
import ThresholdConfigView from "../components/BuildingAdmin/ThresholdConfigView";
import TipsManagementView from "../components/BuildingAdmin/TipsManagementView";

const MOCK_ROOMS = [
    { id: 1, name: "Büro 1.01", temperature: 23.4, humidity: 58, airQuality: 420 },
    { id: 2, name: "Konferenz 2.A", temperature: 27.1, humidity: 72, airQuality: 810 },
    { id: 3, name: "Kantine", temperature: 24.0, humidity: 65, airQuality: 950 }
];

type View = "rooms" | "thresholds" | "tips";

const BuildingAdminDashboard: React.FC = () => {
    const [view, setView] = useState<View>("rooms");

    return (
        <div style={{ display: "flex", flexDirection: "column", minHeight: "100vh" }}>
            <NavbarComponent />

            <div style={{ display: "flex", flex: 1 }}>
                <BuildingSidebar view={view} onSelect={setView} />

                {view === "rooms" && <RoomDataView rooms={MOCK_ROOMS} />}
                {view === "thresholds" && <ThresholdConfigView rooms={MOCK_ROOMS} />}
                {view === "tips" && <TipsManagementView />}
            </div>

            <FooterComponent />
        </div>
    );
};

export default BuildingAdminDashboard;