/**
 * This code is part of the skeleton project provided for students of the course "Software
 * Engineering" offered by Innsbruck University.
 */

import HomePage from "./views/HomePage";
import ManageUsers from "./views/ManageUsers";
import Login from "./views/Login";
import Logout from "./views/Logout";
import {ROUTES} from "./utilities/routes.paths";
import EmployeeDashboard from "./views/EmployeeDashboard";
import CompanyDashboard from "./views/CompanyDashboard";
import BuildingAdminDashboard from "./views/BuildingAdminDashboard";
import SystemAdminDashboard from "./views/SystemAdminDashboard";
import ManagerDashboard from "./views/ManagerDashboard";


/**
 * Define the routes of the application.
 */

export const HomePageRoute = {
    url: ROUTES.HOME,
    component: HomePage
}

export const ManageUsersRoute = {
    url: ROUTES.MANAGE_USERS,
    component: ManageUsers
}
export const LoginsRoute = {
    url: ROUTES.LOGIN,
    component: Login
}
export const LogoutsRoute = {
    url: ROUTES.LOGOUT,
    component: Logout
}

export const ManagerDashboardRoute ={
    url: ROUTES.DASHBOARD,
    component: ManagerDashboard
}

export const EmployeeDashboardRoute = {
    url: "/employeedashboard",
    component: EmployeeDashboard
};

export const CompanyDashboardRoute = {
    url: "companydasboard",
    component: CompanyDashboard
}

export const BuildingAdminDashboardRoute = {
    url: "buildingadmindashboard",
    component: BuildingAdminDashboard
}

export const SystemAdminDashboardRoute = {
    url: "systemadmindashboard",
    component: SystemAdminDashboard
}