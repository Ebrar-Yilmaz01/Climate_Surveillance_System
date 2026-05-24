import { AxiosResponse } from "axios";

import api from "./api";

// ─────────────────────────────
// TYPES
// ─────────────────────────────

export type RoomStatus =
    | "ok"
    | "warning"
    | "critical";

export interface DepartmentRoom {

    roomId: number;

    roomName: string;

    roomType: string;

    floor: number;

    timestamp: string | null;

    temperature: number | null;

    humidity: number | null;

    airQuality: number | null;

    privacyModeActive: boolean;
}

export interface DepartmentAlert {

    id: number;

    roomId: number;

    measurementType: string;

    threshold: number;

    actualValue: number;

    severity: string;

    startTime: string;

    endTime: string | null;

    tipId: number | null;

    tipText: string | null;
}

export interface DepartmentAbsence {

    id: number;

    startDate: string;

    endDate: string;

    type: string;
}

export interface DepartmentOverview {

    departmentId: number;

    totalRooms: number;

    officeRooms: number;

    commonRooms: number;

    totalAlerts: number;

    activeAlerts: number;
}

// ─────────────────────────────
// OVERVIEW
// ─────────────────────────────

export const getDepartmentOverview =
    (): Promise<AxiosResponse<DepartmentOverview>> =>
        api.get("/department/overview");

// ─────────────────────────────
// ROOMS
// ─────────────────────────────

export const getDepartmentRooms =
    (): Promise<AxiosResponse<DepartmentRoom[]>> =>
        api.get("/department/rooms");

// ─────────────────────────────
// ALERTS
// ─────────────────────────────

export const getDepartmentAlerts =
    (): Promise<AxiosResponse<DepartmentAlert[]>> =>
        api.get("/department/alerts");

// ─────────────────────────────
// ABSENCES
// ─────────────────────────────

export const getDepartmentAbsences =
    (): Promise<AxiosResponse<DepartmentAbsence[]>> =>
        api.get("/department/absences");

// ─────────────────────────────
// ROOM HISTORY
// ─────────────────────────────

export const getRoomHistory = (

    roomId: number,

    from: string,

    to: string,

    granularity:
        "raw"
        | "hourly"
        | "daily"
        | "monthly"

) =>

    api.get(

        `/department/rooms/${roomId}/history`,

        {
            params: {
                from,
                to,
                granularity
            }
        }
    );