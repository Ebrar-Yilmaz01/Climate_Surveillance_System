import React from "react";

type Room = {
    id: number;
    name: string;
};

interface SidebarProps {
    myRoom: Room;
    sharedRooms: Room[];
    view: any;
    onSelectRoom: (room: Room) => void;
    onSelectAbsence: () => void;
}

const Sidebar: React.FC<SidebarProps> = ({
                                             myRoom,
                                             sharedRooms,
                                             view,
                                             onSelectRoom,
                                             onSelectAbsence
                                         }) => {

    const isActiveRoom = (room: Room) =>
        view.type === "room" && view.room.id === room.id;

    return (
        <div style={{
            width: 240,
            background: "#020817",
            padding: 20,
            color: "white"
        }}>
            <h3>Mein Raum</h3>
            <div
                onClick={() => onSelectRoom(myRoom)}
                style={{
                    padding: 10,
                    borderRadius: 8,
                    cursor: "pointer",
                    background: isActiveRoom(myRoom) ? "#1e293b" : "transparent"
                }}
            >
                {myRoom.name}
            </div>

            <h3 style={{ marginTop: 30 }}>Allgemeinflächen</h3>
            {sharedRooms.map(room => (
                <div
                    key={room.id}
                    onClick={() => onSelectRoom(room)}
                    style={{
                        padding: 10,
                        marginTop: 8,
                        borderRadius: 8,
                        cursor: "pointer",
                        background: isActiveRoom(room) ? "#1e293b" : "transparent"
                    }}
                >
                    {room.name}
                </div>
            ))}

            <h3 style={{ marginTop: 30 }}>Sonstiges</h3>
            <div
                onClick={onSelectAbsence}
                style={{
                    padding: 10,
                    borderRadius: 8,
                    cursor: "pointer",
                    background: view.type === "absence" ? "#1e293b" : "transparent"
                }}
            >
                📅 Abwesenheiten
            </div>
        </div>
    );
};

export default Sidebar;