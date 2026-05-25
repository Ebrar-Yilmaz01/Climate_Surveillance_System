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

    const itemStyle = (active: boolean): React.CSSProperties => ({
        display: "block",
        width: "100%",
        padding: 10,
        marginTop: 8,
        borderRadius: 8,
        cursor: "pointer",
        background: active ? "#1e293b" : "transparent",
        color: "white",
        border: "none",
        textAlign: "left"
    });

    return (
        <div
            style={{
                width: 240,
                background: "#020817",
                padding: 20,
                color: "white"
            }}
        >
            <h3>Mein Raum</h3>
            <button
                type="button"
                onClick={() => onSelectRoom(myRoom)}
                style={{ ...itemStyle(isActiveRoom(myRoom)), marginTop: 0 }}
            >
                {myRoom.name}
            </button>

            <h3 style={{ marginTop: 30 }}>Allgemeinflächen</h3>
            {sharedRooms.map((room) => (
                <button
                    type="button"
                    key={room.id}
                    onClick={() => onSelectRoom(room)}
                    style={itemStyle(isActiveRoom(room))}
                >
                    {room.name}
                </button>
            ))}

            <h3 style={{ marginTop: 30 }}>Sonstiges</h3>
            <button
                type="button"
                onClick={onSelectAbsence}
                style={itemStyle(view.type === "absence")}
            >
                📅 Abwesenheiten
            </button>
        </div>
    );
};

export default Sidebar;