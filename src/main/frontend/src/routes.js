/**
 * This code is part of the skeleton project provided for students of the course "Software
 * Engineering" offered by Innsbruck University.
 */

import HomePage from "./views/HomePage";
import ManageUsers from "./views/ManageUsers";
import Login from "./views/Login";
import Logout from "./views/Logout";

import ManagerDashboard         from "./views/ManagerDashboard";
import RoomDetail        from "./views/Roomdetail";
import ThresholdSettings from "./views/ThresholdSettings";
import EmployeeDashboard from "./views/EmployeeDashboard";
import CompanyDashboard from "./views/CompanyDashboard";
import BuildingAdminDashboard from "./views/BuildingAdminDashboard";
import SystemAdminDashboard from "./views/SystemAdminDashboard";
/**
 * Define the routes of the application.
 */

export const HomePageRoute = {
    url: '/',
    component: HomePage
}

export const ManageUsersRoute = {
    url: '/manage-users',
    component: ManageUsers
}
export const LoginsRoute = {
    url: '/login',
    component: Login
}
export const LogoutsRoute = {
    url: '/logout',
    component: Logout
}

export const ManagerDashboardRoute = {
    url:       "/managerdashboard",
    component: ManagerDashboard,
};

// RoomDetail reads the room id via useParams() — no props needed
export const RoomDetailRoute = {
    url:       "/rooms/:id",
    component: RoomDetail,
};

export const ThresholdSettingsRoute = {
    url:       "/settings/thresholds",
    component: ThresholdSettings,
};

export const EmployeeDashboardRoute = {
    url: "/employeedashboard",
    component: EmployeeDashboard,
};

export const CompanyDashboardRoute = {
    url: "/companydashboard",
    component: CompanyDashboard,
}

export const BuildingAdminDashboardRoute = {
    url: "/buildingadmindashboard",
    component: BuildingAdminDashboard
}

export const SystemAdminDashboardRoute = {
    url: "/systemadmindashboard",
    component: SystemAdminDashboard
}