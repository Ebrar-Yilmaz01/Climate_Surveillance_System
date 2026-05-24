import { AxiosResponse } from "axios";

import api from "./api";

// ─────────────────────────────
// OVERVIEW
// ─────────────────────────────

export interface DepartmentMetric {

    departmentId: number;

    departmentName: string;

    averageTemperature: number;

    averageHumidity: number;

    averageAirQuality: number;
}

export interface CompanyDashboardData {

    averageTemperature: number;

    averageHumidity: number;

    averageAirQuality: number;

    totalActiveAlerts: number;

    departmentMetrics: DepartmentMetric[];
}

// ─────────────────────────────
// VIOLATIONS
// ─────────────────────────────

export interface DepartmentViolation {

    departmentId: number;

    departmentName: string;

    violationCount: number;
}

// ─────────────────────────────
// TRENDS
// ─────────────────────────────

export interface TrendPoint {

    periodStart: string;

    periodEnd: string;

    averageTemperature: number;

    averageHumidity: number;

    averageAirQuality: number;
}

// ─────────────────────────────
// API CALLS
// ─────────────────────────────

// OVERVIEW
export const getCompanyDashboard =
    (): Promise<
        AxiosResponse<CompanyDashboardData>
    > =>
        api.get("/management/dashboard");

// VIOLATIONS
export const getDepartmentViolations = (

    from: string,

    to: string

): Promise<
    AxiosResponse<DepartmentViolation[]>
> =>

    api.get(

        "/management/violations/departments",

        {
            params: {
                from,
                to
            }
        }
    );

// TRENDS
export const getTrendData = (

    from: string,

    to: string,

    granularity:
        "daily"
        | "weekly"
        | "monthly"

): Promise<
    AxiosResponse<TrendPoint[]>
> =>

    api.get(

        "/management/trends",

        {
            params: {
                from,
                to,
                granularity
            }
        }
    );