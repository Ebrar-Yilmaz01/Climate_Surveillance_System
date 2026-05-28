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
    temperatureMin: number | null;
    humidityMax: number;
    humidityMin: number | null;
    airQualityMin: number | null;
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

export interface TipCreatePayload {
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

export const getRoomsWithClimate = (): Promise<AxiosResponse<RoomClimate[]>> =>
    api.get<RoomClimate[]>("/building/rooms");

// ─────────────────────────────
// ROOM HISTORY
// ─────────────────────────────

export const getRoomHistory = (
    roomId: number
) => {

    const now = new Date();

    const from = new Date();

    // 30 Tage zurück
    from.setDate(
        from.getDate() - 30
    );

    return api.get(

        `/building/rooms/${roomId}/data`,

        {

            params: {

                from:
                    from.toISOString(),

                to:
                    now.toISOString(),

                granularity:
                    "daily"
            }
        }
    );
};

// ─────────────────────────────
// ALERTS
// ─────────────────────────────

export const getBuildingAlerts = (): Promise<AxiosResponse<BuildingAlert[]>> =>
    api.get<BuildingAlert[]>("/building/alerts");

// ─────────────────────────────
// THRESHOLDS
// ─────────────────────────────

export const getThresholds = (
    roomId: number
): Promise<AxiosResponse<ThresholdConfig>> =>
    api.get<ThresholdConfig>(`/building/rooms/${roomId}/thresholds`);

export const updateThresholds = (
    roomId: number,
    thresholds: ThresholdConfig
): Promise<AxiosResponse<ThresholdConfig>> =>
    api.put<ThresholdConfig>(`/building/rooms/${roomId}/thresholds`, thresholds);

// ─────────────────────────────
// TIPS
// ─────────────────────────────

export const getTips = (): Promise<AxiosResponse<Tip[]>> =>
    api.get<Tip[]>("/building/tips");

export const createTip = (
    tip: TipCreatePayload
): Promise<AxiosResponse<Tip>> =>
    api.post<Tip>("/building/tips", tip);

export const deleteTip = (
    id: number
): Promise<AxiosResponse<void>> =>
    api.delete<void>(`/building/tips/${id}`);