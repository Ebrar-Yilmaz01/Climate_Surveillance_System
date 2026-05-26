import React, { useEffect, useState } from "react";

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

type ViewMode = "room" | "absence";

// ─────────────────────────────────────────────
// COMPONENT
// ─────────────────────────────────────────────

const EmployeeDashboard: React.FC = () => {
    // ─────────────────────────────────────────
    // STATE
    // ─────────────────────────────────────────

    const [myRoom, setMyRoom] = useState<DashboardRoom | null>(null);
    const [sharedRooms, setSharedRooms] = useState<DashboardRoom[]>([]);
    const [view, setView] = useState<ViewMode>("room");
    const [selectedRoom, setSelectedRoom] = useState<DashboardRoom | null>(null);
    const [loading, setLoading] = useState(true);

    // ─────────────────────────────────────────
    // API CALLS
    // ─────────────────────────────────────────

    useEffect(() => {
        Promise.all<any>([
            getOwnOfficeClimate(),
            getCommonAreas()
        ])
            .then(([officeRes, commonRes]) => {
                // ─────────────────────────────
                // OWN OFFICE
                // ─────────────────────────────

                const officeData = officeRes.data;

                const office: DashboardRoom = {
                    id: officeData.roomId,
                    name: officeData.roomName,
                    type: "personal",
                    sensors: {
                        temperature: officeData.temperature,
                        humidity: officeData.humidity,
                        airQuality: officeData.airQuality
                    }
                };

                setMyRoom(office);
                setSelectedRoom(office);
                setView("room");

                // ─────────────────────────────
                // COMMON AREAS
                // ─────────────────────────────

                const mappedSharedRooms: DashboardRoom[] = commonRes.data.map(
                    (room: EmployeeClimate) => ({
                        id: room.roomId,
                        name: room.roomName,
                        type: "shared",
                        sensors: {
                            temperature: room.temperature,
                            humidity: room.humidity,
                            airQuality: room.airQuality
                        }
                    })
                );

                setSharedRooms(mappedSharedRooms);
            })
            .catch((error) => {
                console.error("EmployeeDashboard Error:", error);
            })
            .finally(() => {
                setLoading(false);
            });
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
                Lade Daten...
            </div>
        );
    }

    // ─────────────────────────────────────────
    // SAFETY CHECK
    // ─────────────────────────────────────────

    if (!myRoom || !selectedRoom) {
        return (
            <div
                style={{
                    color: "white",
                    padding: 40
                }}
            >
                You are not assigned to a room or department.
            </div>
        );
    }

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
                    myRoom={myRoom}
                    sharedRooms={sharedRooms}
                    view={view}
                    onSelectRoom={(room: any) => {
                        setSelectedRoom({
                            id: room.id,
                            name: room.name,
                            type: room.type ?? "shared",
                            sensors: room.sensors ?? {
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
                    <RoomView room={selectedRoom} />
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