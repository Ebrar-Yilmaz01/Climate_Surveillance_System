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
    EmployeeAbsence,
    getOwnOfficeClimate,
    getCommonAreas,
    getOwnAbsences
} from "../utilities/employeeApi";

// ─────────────────────────────────────────────
// ROOM TYPE
// ─────────────────────────────────────────────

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

// ─────────────────────────────────────────────
// VIEW TYPE
// ─────────────────────────────────────────────

type View =
    | {
    type: "room";
    room: Room;
}
    | {
    type: "absence";
};

// ─────────────────────────────────────────────
// COMPONENT
// ─────────────────────────────────────────────

const EmployeeDashboard: React.FC = () => {

    // ─────────────────────────────────────────
    // STATE
    // ─────────────────────────────────────────

    const [myRoom, setMyRoom] =
        useState<Room | null>(null);

    const [sharedRooms, setSharedRooms] =
        useState<Room[]>([]);

    const [absences, setAbsences] =
        useState<EmployeeAbsence[]>([]);

    const [view, setView] =
        useState<View | null>(null);

    const [loading, setLoading] =
        useState(true);

    // ─────────────────────────────────────────
    // API CALLS
    // ─────────────────────────────────────────

    useEffect(() => {

        Promise.all<any>([

            getOwnOfficeClimate(),

            getCommonAreas(),

            getOwnAbsences()

        ])
            .then(([officeRes, commonRes, absenceRes]) => {

                // ─────────────────────────────
                // OWN OFFICE
                // ─────────────────────────────

                const officeData =
                    officeRes.data;

                const office: Room = {

                    id:
                    officeData.roomId,

                    name:
                    officeData.roomName,

                    type:
                        "personal",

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

                // default view
                setView({

                    type: "room",

                    room: office
                });

                // ─────────────────────────────
                // COMMON AREAS
                // ─────────────────────────────

                const mappedSharedRooms: Room[] =

                    commonRes.data.map(

                        (
                            room: EmployeeClimate
                        ) => ({

                            id:
                            room.roomId,

                            name:
                            room.roomName,

                            type:
                                "shared",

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

                // ─────────────────────────────
                // ABSENCES
                // ─────────────────────────────

                setAbsences(
                    absenceRes.data
                );

            })

            .catch((error) => {

                console.error(
                    "EmployeeDashboard Error:",
                    error
                );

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

    if (!myRoom || !view) {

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

                    onSelectRoom={(room) =>

                        setView({

                            type: "room",

                            room
                        })
                    }

                    onSelectAbsence={() =>

                        setView({

                            type: "absence"
                        })
                    }
                />

                {/* ROOM VIEW */}
                {view.type === "room" && (

                    <RoomView
                        room={view.room}
                    />

                )}

                {/* ABSENCE VIEW */}
                {view.type === "absence" && (

                    <AbsenceView />

                )}

            </div>

            {/* FOOTER */}
            <FooterComponent />

        </div>
    );
};

export default EmployeeDashboard;