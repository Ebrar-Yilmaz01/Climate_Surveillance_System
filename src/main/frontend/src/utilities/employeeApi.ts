import { AxiosResponse } from "axios";

import api from "./api";

// ─────────────────────────────
// TYPES
// ─────────────────────────────

export interface EmployeeClimate {

    roomId: number;

    roomName: string;

    timestamp: string;

    temperature: number;

    humidity: number;

    airQuality: number;

    privacyModeActive: boolean;
}

export interface EmployeeAlert {

    id: number;
}

export interface EmployeeAbsence {

    id: number;

    startDate: string;

    endDate: string;

    type: string;
}

// ─────────────────────────────
// API CALLS
// ─────────────────────────────

// OWN OFFICE
export const getOwnOfficeClimate =
    (): Promise<AxiosResponse<EmployeeClimate>> =>
        api.get("/user/office/climate");

// COMMON AREAS
export const getCommonAreas =
    (): Promise<AxiosResponse<EmployeeClimate[]>> =>
        api.get("/user/common-areas");

// ACTIVE ALERTS
export const getActiveAlerts =
    (): Promise<AxiosResponse<EmployeeAlert[]>> =>
        api.get("/user/alerts/active");

// ABSENCES
export const getOwnAbsences =
    (): Promise<AxiosResponse<EmployeeAbsence[]>> =>
        api.get("/user/absences");