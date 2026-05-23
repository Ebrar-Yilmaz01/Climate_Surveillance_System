import React, {
    useEffect,
    useState
} from "react";

import NavbarComponent from "../components/NavbarComponent";

import { FooterComponent } from "../components/FooterComponent";

import {

    ResponsiveContainer,

    LineChart,

    Line,

    XAxis,

    YAxis,

    Tooltip,

    CartesianGrid,

    BarChart,

    Bar

} from "recharts";

import {

    CompanyDashboardData,

    DepartmentViolation,

    TrendPoint,

    getCompanyDashboard,

    getDepartmentViolations,

    getTrendData

} from "../utilities/companyApi";

// ─────────────────────────────────────────────
// COMPONENT
// ─────────────────────────────────────────────

const CompanyDashboard: React.FC = () => {

    // ─────────────────────────────────────────
    // STATE
    // ─────────────────────────────────────────

    const [dashboard, setDashboard] =
        useState<CompanyDashboardData | null>(null);

    const [violations, setViolations] =
        useState<DepartmentViolation[]>([]);

    const [trends, setTrends] =
        useState<TrendPoint[]>([]);

    const [loading, setLoading] =
        useState(true);

    // ─────────────────────────────────────────
    // LOAD DATA
    // ─────────────────────────────────────────

    useEffect(() => {

        const now =
            new Date();

        const before =
            new Date();

        before.setDate(
            now.getDate() - 30
        );

        Promise.all<any>([

            getCompanyDashboard(),

            getDepartmentViolations(

                before.toISOString(),

                now.toISOString()

            ),

            getTrendData(

                before.toISOString(),

                now.toISOString(),

                "weekly"

            )

        ])

            .then(([dashboardRes, violationsRes, trendRes]) => {

                setDashboard(
                    dashboardRes.data
                );

                setViolations(
                    violationsRes.data
                );

                setTrends(
                    trendRes.data
                );

            })

            .catch((error) => {

                console.error(
                    "Loading company dashboard failed:",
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

    if (loading || !dashboard) {

        return (

            <div
                style={{
                    color: "white",
                    padding: 30
                }}
            >
                Lade Unternehmensdaten...
            </div>
        );
    }

    // ─────────────────────────────────────────
    // KPIs
    // ─────────────────────────────────────────

    const criticalDepartments =
        violations.filter(

            (v) => v.violationCount > 10

        ).length;

    // ─────────────────────────────────────────
    // RENDER
    // ─────────────────────────────────────────

    return (

        <div
            style={{
                minHeight: "100vh",

                background: "#020817",

                color: "#fff",

                display: "flex",

                flexDirection: "column"
            }}
        >

            {/* NAVBAR */}
            <NavbarComponent />

            {/* CONTENT */}
            <div
                style={{
                    flex: 1,

                    padding: 30
                }}
            >

                <h1>
                    Unternehmens Dashboard
                </h1>

                {/* ───────────────────────── */}
                {/* KPI CARDS */}
                {/* ───────────────────────── */}

                <div
                    style={{

                        display: "grid",

                        gridTemplateColumns:
                            "repeat(auto-fit, minmax(220px, 1fr))",

                        gap: 20,

                        marginTop: 30
                    }}
                >

                    {/* Departments */}
                    <div
                        style={cardStyle}
                    >
                        <h3>
                            Abteilungen
                        </h3>

                        <div style={valueStyle}>
                            {
                                dashboard.departmentMetrics.length
                            }
                        </div>

                    </div>

                    {/* Alerts */}
                    <div
                        style={cardStyle}
                    >
                        <h3>
                            Aktive Alerts
                        </h3>

                        <div style={valueStyle}>
                            {
                                dashboard.totalActiveAlerts
                            }
                        </div>

                    </div>

                    {/* Critical */}
                    <div
                        style={cardStyle}
                    >
                        <h3>
                            Kritische Bereiche
                        </h3>

                        <div style={valueStyle}>
                            {
                                criticalDepartments
                            }
                        </div>

                    </div>

                    {/* Air Quality */}
                    <div
                        style={cardStyle}
                    >
                        <h3>
                            Ø Luftqualität
                        </h3>

                        <div style={valueStyle}>
                            {
                                dashboard.averageAirQuality
                            }
                            {" ppm"}
                        </div>

                    </div>

                </div>

                {/* ───────────────────────── */}
                {/* CHARTS */}
                {/* ───────────────────────── */}

                <div
                    style={{

                        display: "grid",

                        gridTemplateColumns:
                            "1fr 1fr",

                        gap: 24,

                        marginTop: 40
                    }}
                >

                    {/* TREND CHART */}
                    <div
                        style={chartCardStyle}
                    >

                        <h3>
                            Luftqualitäts-Trend
                        </h3>

                        <div
                            style={{
                                height: 300
                            }}
                        >

                            <ResponsiveContainer
                                width="100%"
                                height="100%"
                            >

                                <LineChart
                                    data={trends}
                                >

                                    <CartesianGrid stroke="#334155" />

                                    <XAxis
                                        dataKey="periodStart"

                                        tickFormatter={(value) =>
                                            new Date(value)
                                                .toLocaleDateString()
                                        }
                                    />

                                    <YAxis />

                                    <Tooltip />

                                    <Line
                                        type="monotone"

                                        dataKey="averageAirQuality"

                                        stroke="#3b82f6"

                                        strokeWidth={3}
                                    />

                                </LineChart>

                            </ResponsiveContainer>

                        </div>

                    </div>

                    {/* VIOLATIONS */}
                    <div
                        style={chartCardStyle}
                    >

                        <h3>
                            Grenzwertverletzungen
                        </h3>

                        <div
                            style={{
                                height: 300
                            }}
                        >

                            <ResponsiveContainer
                                width="100%"
                                height="100%"
                            >

                                <BarChart
                                    data={violations}
                                >

                                    <CartesianGrid stroke="#334155" />

                                    <XAxis
                                        dataKey="departmentName"
                                    />

                                    <YAxis />

                                    <Tooltip />

                                    <Bar
                                        dataKey="violationCount"

                                        fill="#ef4444"
                                    />

                                </BarChart>

                            </ResponsiveContainer>

                        </div>

                    </div>

                </div>

                {/* ───────────────────────── */}
                {/* DEPARTMENT METRICS */}
                {/* ───────────────────────── */}

                <div
                    style={{
                        marginTop: 40
                    }}
                >

                    <h2>
                        Abteilungsmetriken
                    </h2>

                    <div
                        style={{
                            marginTop: 20
                        }}
                    >

                        {dashboard.departmentMetrics.map((dep) => (

                            <div

                                key={dep.departmentId}

                                style={{

                                    background: "#0f172a",

                                    padding: 20,

                                    borderRadius: 12,

                                    marginBottom: 14,

                                    display: "grid",

                                    gridTemplateColumns:
                                        "2fr 1fr 1fr 1fr",

                                    gap: 16
                                }}
                            >

                                <div>
                                    🏢 {dep.departmentName}
                                </div>

                                <div>
                                    🌡️ {dep.averageTemperature.toFixed(1)}°C
                                </div>

                                <div>
                                    💧 {dep.averageHumidity.toFixed(1)}%
                                </div>

                                <div>
                                    🌬️ {dep.averageAirQuality} ppm
                                </div>

                            </div>

                        ))}

                    </div>

                </div>

            </div>

            {/* FOOTER */}
            <FooterComponent />

        </div>
    );
};

// ─────────────────────────────────────────────
// STYLES
// ─────────────────────────────────────────────

const cardStyle: React.CSSProperties = {

    background: "#0f172a",

    padding: 24,

    borderRadius: 14
};

const chartCardStyle: React.CSSProperties = {

    background: "#0f172a",

    padding: 24,

    borderRadius: 14
};

const valueStyle: React.CSSProperties = {

    marginTop: 14,

    fontSize: 32,

    fontWeight: 700
};

export default CompanyDashboard;