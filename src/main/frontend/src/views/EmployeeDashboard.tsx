import React, {
    useEffect,
    useState
} from "react";

import Sidebar from "../components/EmployeeDashboard/EmployeeSidebar";
import RoomView from "../components/EmployeeDashboard/EmployeeRoomView";
import AbsenceView from "../components/EmployeeDashboard/AbsenceView";

import NavbarComponent from "../components/NavbarComponent";
import { FooterComponent } from "../components/FooterComponent";

import {
    EmployeeClimate,
    getOwnOfficeClimate,
    getCommonAreas
} from "../utilities/employeeApi";

// ─────────────────────────────────────────────
// ROOM TYPE
// ─────────────────────────────────────────────

type DashboardRoom = {
    id: number;
    name: string;
    type: "personal" | "shared";
    sensors: {
        temperature: number;
        humidity: number;
        airQuality: number;
    };
};

// ─────────────────────────────────────────────
// VIEW TYPE
// ─────────────────────────────────────────────

type ViewMode =
    | "room"
    | "absence";

// ─────────────────────────────────────────────
// COMPONENT
// ─────────────────────────────────────────────

const EmployeeDashboard: React.FC = () => {

    // ─────────────────────────────────────────
    // STATE
    // ─────────────────────────────────────────

    const [myRoom, setMyRoom] =
        useState<DashboardRoom | null>(null);

    const [sharedRooms, setSharedRooms] =
        useState<DashboardRoom[]>([]);

    const [view, setView] =
        useState<ViewMode>("room");

    const [selectedRoom, setSelectedRoom] =
        useState<DashboardRoom | null>(null);

    const [loading, setLoading] =
        useState(true);

    const [privacyMode, setPrivacyMode] =
        useState(false);

    // ─────────────────────────────────────────
    // API CALLS
    // ─────────────────────────────────────────

    useEffect(() => {

        const loadDashboard =
            async () => {

                try {

                    // ─────────────────────────
                    // COMMON AREAS
                    // ─────────────────────────

                    const commonRes =
                        await getCommonAreas();

                    const mappedSharedRooms:
                        DashboardRoom[] =

                        commonRes.data.map(
                            (room: EmployeeClimate) => ({

                                id: room.roomId,

                                name: room.roomName,

                                type: "shared",

                                sensors: {

                                    temperature:
                                    room.temperature,

                                    humidity:
                                    room.humidity,

                                    airQuality:
                                    room.airQuality
                                }
                            })
                        );

                    setSharedRooms(
                        mappedSharedRooms
                    );

                } catch (error) {

                    console.error(
                        "Loading common areas failed:",
                        error
                    );
                }

                try {

                    // ─────────────────────────
                    // PERSONAL ROOM
                    // ─────────────────────────

                    const officeRes =
                        await getOwnOfficeClimate();

                    const officeData =
                        officeRes.data;

                    const office:
                        DashboardRoom = {

                        id: officeData.roomId,

                        name:
                        officeData.roomName,

                        type: "personal",

                        sensors: {

                            temperature:
                            officeData.temperature,

                            humidity:
                            officeData.humidity,

                            airQuality:
                            officeData.airQuality
                        }
                    };

                    setMyRoom(office);

                    setSelectedRoom(office);

                } catch (error: any) {

                    console.error(
                        "Loading office failed:",
                        error
                    );

                    if (
                        error.response?.status === 422
                    ) {

                        setPrivacyMode(true);
                    }
                }

                setLoading(false);
            };

        loadDashboard();

    }, []);

    // ─────────────────────────────────────────
    // LOADING
    // ─────────────────────────────────────────

    if (loading) {

        return (

            <div
                style={{
                    color: "white",
                    padding: 40
                }}
            >
                Loading data...
            </div>
        );
    }

    // ─────────────────────────────────────────
    // FALLBACK ROOM
    // ─────────────────────────────────────────

    const fallbackRoom: DashboardRoom = {

        id: -1,

        name: privacyMode
            ? "Privacy Mode"
            : "No Room",

        type: "personal",

        sensors: {

            temperature: 0,

            humidity: 0,

            airQuality: 0
        }
    };

    // ─────────────────────────────────────────
    // RENDER
    // ─────────────────────────────────────────

    return (

        <div
            style={{
                display: "flex",
                flexDirection: "column",
                minHeight: "100vh"
            }}
        >

            {/* NAVBAR */}

            <NavbarComponent />

            {/* MAIN AREA */}

            <div
                style={{
                    display: "flex",
                    flex: 1
                }}
            >

                {/* SIDEBAR */}

                <Sidebar

                    myRoom={
                        myRoom ||
                        fallbackRoom
                    }

                    sharedRooms={
                        sharedRooms
                    }

                    view={view}

                    onSelectRoom={(room: any) => {

                        setSelectedRoom({

                            id: room.id,

                            name: room.name,

                            type:
                                room.type ??
                                "shared",

                            sensors:
                                room.sensors ?? {

                                    temperature: 0,

                                    humidity: 0,

                                    airQuality: 0
                                }
                        });

                        setView("room");
                    }}

                    onSelectAbsence={() => {

                        setView("absence");

                    }}
                />

                {/* ROOM VIEW */}

                {view === "room" && (

                    selectedRoom?.type === "personal" &&
                    privacyMode ? (

                        <div
                            style={{
                                flex: 1,
                                padding: 30,
                                background: "#020817",
                                color: "white"
                            }}
                        >

                            <h1>
                                Privacy Mode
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
                                Your personal office is currently
                                in privacy mode.

                                <br />
                                <br />

                                Climate data is temporarily unavailable.
                            </div>

                        </div>

                    ) : (

                        selectedRoom && (

                            <RoomView
                                room={selectedRoom}
                            />
                        )

                    )
                )}

                {/* ABSENCE VIEW */}

                {view === "absence" && (

                    <AbsenceView />

                )}

            </div>

            {/* FOOTER */}

            <FooterComponent />

        </div>
    );
};

export default EmployeeDashboard;