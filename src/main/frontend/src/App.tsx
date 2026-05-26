/**
 * This code is part of the skeleton project provided for students of the course "Software
 * Engineering" offered by Innsbruck University.
 */

import './styles/App.css';
import "primereact/resources/themes/lara-light-cyan/theme.css";
import React, { Suspense } from "react";
import { BrowserRouter, Route, Routes } from "react-router-dom";
import {
    HomePageRoute,
    LoginsRoute,
    LogoutsRoute,
    ManageUsersRoute,
    EmployeeDashboardRoute,
    CompanyDashboardRoute,
    ManagerDashboardRoute,
    RoomDetailRoute,
    ThresholdSettingsRoute,
    BuildingAdminDashboardRoute,
    SystemAdminDashboardRoute,
} from "./routes";
import PrivateRoute from './components/PrivateRoute';
import { UserProvider } from "./Contexts/AuthenticatedUserContext";

const App: React.FC = () => {
    const RoomDetailPage = RoomDetailRoute.component as React.ComponentType<any>;
    const ThresholdSettingsPage = ThresholdSettingsRoute.component as React.ComponentType<any>;

    return (
        <UserProvider>
            <Suspense fallback={<div>Loading...</div>}>
                <BrowserRouter>
                    <Routes>
                        <Route path={LoginsRoute.url} element={<LoginsRoute.component />} />

                        {/* Public climate monitoring routes */}
                        <Route path={ManagerDashboardRoute.url} element={<ManagerDashboardRoute.component />} />
                        <Route path={RoomDetailRoute.url} element={<RoomDetailPage />} />
                        <Route path={ThresholdSettingsRoute.url} element={<ThresholdSettingsPage />} />
                        <Route path={EmployeeDashboardRoute.url} element={<EmployeeDashboardRoute.component />} />
                        <Route path={CompanyDashboardRoute.url} element={<CompanyDashboardRoute.component />} />
                        <Route path={BuildingAdminDashboardRoute.url} element={<BuildingAdminDashboardRoute.component />} />
                        <Route path={SystemAdminDashboardRoute.url} element={<SystemAdminDashboardRoute.component />} />

                        {/* Protected Routes (authentication required) */}
                        <Route element={<PrivateRoute />}>
                            <Route path={HomePageRoute.url} element={<HomePageRoute.component />} />
                            <Route path={ManageUsersRoute.url} element={<ManageUsersRoute.component />} />
                            <Route path={LogoutsRoute.url} element={<LogoutsRoute.component />} />
                        </Route>
                        {/* end of protected routes */}
                    </Routes>
                </BrowserRouter>
            </Suspense>
        </UserProvider>
    );
};

export default App;