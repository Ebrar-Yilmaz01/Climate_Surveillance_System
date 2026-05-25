import { AxiosResponse } from "axios";

import api from "./api";

// ─────────────────────────────
// USER TYPES
// ─────────────────────────────

export interface AdminUser {

    id: number;

    username: string;

    password?: string;

    firstName: string;

    lastName: string;

    email: string;

    phone?: string;

    enabled: boolean;

    departmentId: number | null;

    roomId: number | null;

    roles: string[];
}

export interface CreateUserRequest {

    username: string;

    password: string;

    firstName: string;

    lastName: string;

    email: string;

    roles?: string[];

    roomId?: number | null;
}

// ─────────────────────────────
// BUILDING TYPES
// ─────────────────────────────

export interface Building {

    id: number;

    name: string;

    address: string;

    enabled?: boolean;
}

export interface CreateBuildingRequest {

    name: string;

    address: string;
}

// ─────────────────────────────
// DEPARTMENT TYPES
// ─────────────────────────────

export interface Department {

    id: number;

    name: string;

    buildingId: number;

    enabled?: boolean;
}

export interface CreateDepartmentRequest {

    name: string;

    buildingId: number;
}

// ─────────────────────────────
// ROOM TYPES
// ─────────────────────────────

export type RoomType =
    | "OFFICE"
    | "COMMON";

export interface Room {

    id: number;

    name: string;

    roomType: RoomType;

    departmentId: number;

    floor: number;

    minOccupancy: number;

    enabled?: boolean;
}

export interface CreateRoomRequest {

    name: string;

    roomType: RoomType;

    departmentId: number;

    floor: number;

    minOccupancy: number;
}

// ─────────────────────────────
// DEVICE TYPES
// ─────────────────────────────

export type DeviceStatus =
    | "ONLINE"
    | "OFFLINE"
    | "WARNING";

// ─────────────────────────────
// EDGE DEVICE
// ─────────────────────────────

export interface Raspberry {

    id: number;

    deviceId: string;

    name: string;

    roomId: number | null;

    room?: Room;

    status: DeviceStatus;

    lastHeartbeat: string | null;

    notifyBaseUrl?: string;
}

export interface CreateRaspberryRequest {

    name: string;

    status?: DeviceStatus;

    roomId?: number | null;
}

export interface UpdateRaspberryRequest {

    name: string;

    status: DeviceStatus;

    lastHeartbeat?: string | null;

    notifyBaseUrl?: string;
}

// ─────────────────────────────
// SENSOR STATION
// ─────────────────────────────

export interface SensorStation {

    id: number;

    deviceId: string;

    name: string;

    roomId: number | null;

    raspberryId: number | null;

    status: DeviceStatus;
}

export interface CreateSensorStationRequest {

    name: string;

    status?: DeviceStatus;

    roomId?: number | null;
}

export interface UpdateSensorStationRequest {

    name: string;

    status: DeviceStatus;
}

// ─────────────────────────────
// USER ENDPOINTS
// ─────────────────────────────

export const getUsers =
    (): Promise<AxiosResponse<AdminUser[]>> =>
        api.get("/admin/users");

export const createUser =
    (
        user: CreateUserRequest
    ) =>
        api.post(
            "/admin/users",
            user
        );

export const updateUser =
    (
        id: number,

        user: Partial<AdminUser>
    ) =>
        api.put(
            `/admin/users/${id}`,
            user
        );

export const deleteUser =
    (id: number) =>
        api.delete(
            `/admin/users/${id}`
        );

export const updateUserRoles =
    (
        id: number,

        roles: string[]
    ) =>
        api.patch(

            `/admin/users/${id}/roles`,

            {
                roles
            }
        );

export const assignRoom =
    (
        id: number,

        roomId: number | null
    ) =>
        api.put(

            `/admin/users/${id}/room`,

            {
                roomId
            }
        );

// ─────────────────────────────
// BUILDINGS
// ─────────────────────────────

export const getBuildings =
    (): Promise<AxiosResponse<Building[]>> =>
        api.get("/admin/buildings");

export const createBuilding =
    (
        building: CreateBuildingRequest
    ) =>
        api.post(
            "/admin/buildings",
            building
        );

export const updateBuilding =
    (
        id: number,

        building: Partial<Building>
    ) =>
        api.put(
            `/admin/buildings/${id}`,
            building
        );

export const deleteBuilding =
    (id: number) =>
        api.delete(
            `/admin/buildings/${id}`
        );

// ─────────────────────────────
// DEPARTMENTS
// ─────────────────────────────

export const getDepartments =
    (): Promise<AxiosResponse<Department[]>> =>
        api.get("/admin/departments");

export const createDepartment =
    (
        department: CreateDepartmentRequest
    ) =>
        api.post(
            "/admin/departments",
            department
        );

export const updateDepartment =
    (
        id: number,

        department: Partial<Department>
    ) =>
        api.put(
            `/admin/departments/${id}`,
            department
        );

export const deleteDepartment =
    (id: number) =>
        api.delete(
            `/admin/departments/${id}`
        );

// ─────────────────────────────
// ROOMS
// ─────────────────────────────

export const getRooms =
    (): Promise<AxiosResponse<Room[]>> =>
        api.get("/admin/rooms");

export const createRoom =
    (
        room: CreateRoomRequest
    ) =>
        api.post(
            "/admin/rooms",
            room
        );

export const updateRoom =
    (
        id: number,

        room: Partial<Room>
    ) =>
        api.put(
            `/admin/rooms/${id}`,
            room
        );

export const deleteRoom =
    (id: number) =>
        api.delete(
            `/admin/rooms/${id}`
        );

// ─────────────────────────────
// EDGE DEVICES
// ─────────────────────────────

export const getRaspberries =
    (): Promise<AxiosResponse<Raspberry[]>> =>
        api.get("/admin/raspberries");

export const createRaspberry =
    (
        raspberry: CreateRaspberryRequest
    ) =>
        api.post(
            "/admin/raspberries",
            raspberry
        );

export const updateRaspberry =
    (
        id: number,

        raspberry: UpdateRaspberryRequest
    ) =>
        api.put(
            `/admin/raspberries/${id}`,
            raspberry
        );

export const assignRaspberryRoom =
    (
        id: number,

        roomId: number | null
    ) =>
        api.put(

            `/admin/raspberries/${id}/room`,

            {
                roomId,
                raspberryId: id
            }
        );

export const deleteRaspberry =
    (id: number) =>
        api.delete(
            `/admin/raspberries/${id}`
        );

// ─────────────────────────────
// SENSOR STATIONS
// ─────────────────────────────

export const getSensorStations =
    (): Promise<AxiosResponse<SensorStation[]>> =>
        api.get("/admin/sensorstations");

export const createSensorStation =
    (
        sensorStation: CreateSensorStationRequest
    ) =>
        api.post(
            "/admin/sensorstations",
            sensorStation
        );

export const updateSensorStation =
    (
        id: number,

        sensorStation: UpdateSensorStationRequest
    ) =>
        api.put(
            `/admin/sensorstations/${id}`,
            sensorStation
        );

export const assignSensorStationRoom =
    (
        id: number,

        roomId: number | null
    ) =>
        api.put(

            `/admin/sensorstations/${id}/room`,

            {
                roomId
            }
        );

export const assignSensorStationToRaspberry =
    (
        id: number,

        raspberryId: number | null
    ) =>
        api.post(

            `/admin/sensorstations/${id}/assign`,

            {
                raspberryId
            }
        );

export const deleteSensorStation =
    (id: number) =>
        api.delete(
            `/admin/sensorstations/${id}`
        );