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
    ThresholdSettingsRoute, BuildingAdminDashboardRoute, SystemAdminDashboardRoute,
} from "./routes";
import PrivateRoute from './components/PrivateRoute';
import { UserProvider } from "./Contexts/AuthenticatedUserContext";

const App: React.FC = () => {
    return (
        <UserProvider>
            <Suspense fallback={<div>Loading...</div>}>
                <BrowserRouter>
                    <Routes>
                        <Route path={LoginsRoute.url} Component={LoginsRoute.component} />

                        {/* Public climate monitoring routes */}
                        <Route path={ManagerDashboardRoute.url}         Component={ManagerDashboardRoute.component} />
                        <Route path={RoomDetailRoute.url}        Component={RoomDetailRoute.component} />
                        <Route path={ThresholdSettingsRoute.url} Component={ThresholdSettingsRoute.component} />
                        <Route path={EmployeeDashboardRoute.url} Component={EmployeeDashboardRoute.component} />
                        <Route path={CompanyDashboardRoute.url} Component={CompanyDashboardRoute.component} />
                        <Route path={BuildingAdminDashboardRoute.url} Component={BuildingAdminDashboardRoute.component} />
                        <Route path={SystemAdminDashboardRoute.url} Component={SystemAdminDashboardRoute.component} />

                        {/* Protected Routes (authentication required) */}
                        <Route element={<PrivateRoute />}>
                            <Route path={HomePageRoute.url}    Component={HomePageRoute.component} />
                            <Route path={ManageUsersRoute.url} Component={ManageUsersRoute.component} />
                            <Route path={LogoutsRoute.url}     Component={LogoutsRoute.component} />
                        </Route>
                        {/* end of protected routes */}
                    </Routes>
                </BrowserRouter>
            </Suspense>
        </UserProvider>
    );
};

export default App;