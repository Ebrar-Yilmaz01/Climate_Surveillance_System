/**
 * This code is part of the skeleton project provided for students of the course "Software
 * Engineering" offered by Innsbruck University.
 */

import HomePage from "./views/HomePage";
import Login from "./views/Login";
import Logout from "./views/Logout";
import EmployeeDashboard from "./views/EmployeeDashboard";
import CompanyDashboard from "./views/CompanyDashboard";
import BuildingAdminDashboard from "./views/BuildingAdminDashboard";
import SystemAdminDashboard from "./views/SystemAdminDashboard";
import ManagerDashboard from "./views/ManagerDashboard";
import {ROUTES} from "./utilities/routes.paths";

/**
 * Define the routes of the application.
 */

export const HomePageRoute = {
    url: ROUTES.HOME,
    component: HomePage
};

export const LoginsRoute = {
    url: ROUTES.LOGIN,
    component: Login
};

export const LogoutsRoute = {
    url: ROUTES.LOGOUT,
    component: Logout
};

export const ManagerDashboardRoute = {
    url: ROUTES.DASHBOARD,
    component: ManagerDashboard
};

export const EmployeeDashboardRoute = {
    url: ROUTES.EMPLOYEE_DASHBOARD,
    component: EmployeeDashboard
};

export const CompanyDashboardRoute = {
    url: ROUTES.COMPANY_DASHBOARD,
    component: CompanyDashboard
};

export const BuildingAdminDashboardRoute = {
    url: ROUTES.BUILDING_ADMIN_DASHBOARD,
    component: BuildingAdminDashboard
};

export const SystemAdminDashboardRoute = {
    url: ROUTES.SYSTEM_ADMIN_DASHBOARD,
    component: SystemAdminDashboard
};