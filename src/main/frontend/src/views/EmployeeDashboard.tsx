import React, { useState } from "react";
import Sidebar from "../components/EmployeeDashboard/EmployeeSidebar";
import RoomView from "../components/EmployeeDashboard/EmployeeRoomView";
import AbsenceView from "../components/EmployeeDashboard/AbsenceView";
import NavbarComponent from "../components/NavbarComponent";
import {FooterComponent} from "../components/FooterComponent";

// Typ
type Room = {
    id: number;
    name: string;
    type: "personal" | "shared";
    sensors: {
        temperature: number;
        humidity: number;
        airQuality: number;
    };
};

// Mock Daten
const MOCK_ROOMS: Room[] = [
    {
        id: 1,
        name: "Mein Büro",
        type: "personal",
        sensors: { temperature: 23.4, humidity: 58, airQuality: 420 }
    },
    {
        id: 2,
        name: "Küche",
        type: "shared",
        sensors: { temperature: 24.0, humidity: 65, airQuality: 650 }
    },
    {
        id: 3,
        name: "Meetingraum",
        type: "shared",
        sensors: { temperature: 22.5, humidity: 50, airQuality: 500 }
    }
];

type View =
    | { type: "room"; room: Room }
    | { type: "absence" };

const EmployeeDashboard: React.FC = () => {
    const myRoom = MOCK_ROOMS.find(r => r.type === "personal")!;
    const sharedRooms = MOCK_ROOMS.filter(r => r.type === "shared");

    const [view, setView] = useState<View>({
        type: "room",
        room: myRoom
    });

    return (
        <div style={{ display: "flex", flexDirection: "column", minHeight: "100vh" }}>

            {/* NAVBAR */}
            <NavbarComponent />

            {/* MAIN AREA */}
            <div style={{ display: "flex", flex: 1 }}>

                <Sidebar
                    myRoom={myRoom}
                    sharedRooms={sharedRooms}
                    view={view}
                    onSelectRoom={(room) => setView({ type: "room", room })}
                    onSelectAbsence={() => setView({ type: "absence" })}
                />

                {view.type === "room" && <RoomView room={view.room} />}
                {view.type === "absence" && <AbsenceView />}

            </div>

            {/* FOOTER */}
            <FooterComponent />

        </div>
    );
};

export default EmployeeDashboard;