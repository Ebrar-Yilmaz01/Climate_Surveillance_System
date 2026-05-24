import { AxiosResponse } from "axios";

import api from "./api";

// ─────────────────────────────
// ROOM CLIMATE
// ─────────────────────────────

export interface RoomClimate {

    roomId: number;

    roomName: string;

    roomType: "OFFICE" | "COMMON";

    departmentId: number;

    floor: number;

    timestamp: string | null;

    temperature: number | null;

    humidity: number | null;

    airQuality: number | null;

    privacyModeActive: boolean;
}

// ─────────────────────────────
// ALERTS
// ─────────────────────────────

export interface BuildingAlert {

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

// ─────────────────────────────
// THRESHOLDS
// ─────────────────────────────

export interface ThresholdConfig {

    roomId: number;

    temperatureMax: number;

    temperatureMin: number;

    humidityMax: number;

    humidityMin: number;

    airQualityMax: number;

    airQualityMin: number;
}

// ─────────────────────────────
// TIPS
// ─────────────────────────────

export interface Tip {

    id: number;

    measurementType: string;

    condition: string;

    message: string;
}

// ─────────────────────────────
// HISTORY
// ─────────────────────────────

export interface ClimateDataPoint {

    timestamp: string;

    temperature: number;

    humidity: number;

    airQuality: number;
}

export interface ClimateHistory {

    roomId: number;

    from: string;

    to: string;

    granularity: string;

    points: ClimateDataPoint[];
}

// ─────────────────────────────
// ROOMS
// ─────────────────────────────

export const getRoomsWithClimate =
    (): Promise<AxiosResponse<RoomClimate[]>> =>
        api.get("/building/rooms");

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

        `/building/rooms/${roomId}/data`,

        {
            params: {
                from,
                to,
                granularity
            }
        }
    );

// ─────────────────────────────
// ALERTS
// ─────────────────────────────

export const getBuildingAlerts =
    (): Promise<AxiosResponse<BuildingAlert[]>> =>
        api.get("/building/alerts");

// ─────────────────────────────
// THRESHOLDS
// ─────────────────────────────

export const getThresholds = (
    roomId: number
): Promise<AxiosResponse<ThresholdConfig>> =>
    api.get(
        `/building/rooms/${roomId}/thresholds`
    );

export const updateThresholds = (

    roomId: number,

    threshold: ThresholdConfig

) =>

    api.put(

        `/building/rooms/${roomId}/thresholds`,

        threshold
    );

// ─────────────────────────────
// TIPS
// ─────────────────────────────

export const getTips =
    (): Promise<AxiosResponse<Tip[]>> =>
        api.get("/building/tips");

export const createTip = (

    tip: Omit<Tip, "id">

) =>

    api.post("/building/tips", tip);

export const deleteTip = (
    id: number
) =>
    api.delete(`/building/tips/${id}`);