/**
 * This code is part of the skeleton project provided for students of the course "Software
 * Engineering" offered by Innsbruck University.
 */
import '../styles/App.css';
import "primereact/resources/themes/lara-light-cyan/theme.css";
import React from "react";
import NavbarComponent from "../components/NavbarComponent";
import {FooterComponent} from "../components/FooterComponent";
import Widget from "../components/Widget";
import RoomCard from "../components/RoomCard";
import {useUser} from "../Contexts/AuthenticatedUserContext";
import {UserxRole} from "../generated-skeleton-api";

/**
 * The home page of the application.
 */

/* MOCKING ITEMS*/

const demoRoom = {
    id: 1,
    name: "Büro 1.01",
    floor: 1,
    capacity: 8,
    sensors: {
        temperature: 23.4,
        humidity: 58,
        airQuality: 420
    },
    status: "ok"
};

const statStyle = {
    background: "#1e293b",
    padding: "8px 2px",
    borderRadius: "12px",
    minWidth: "120px",
    textAlign: "center" as const,
    border: "1px solid #334155"
};


const HomePage: React.FC = () => {

    const { currentUser } = useUser();

    const isEmployee =
        currentUser?.roles?.has(UserxRole.EMPLOYEE);

    const isManager =
        currentUser?.roles?.has(UserxRole.MANAGEMENT);

    const isDepartmentHead =
        currentUser?.roles?.has(UserxRole.DEPARTMENT_HEAD);

    const isBuildingAdmin =
        currentUser?.roles?.has(UserxRole.BUILDING_ADMIN);

    const isSystemAdmin =
        currentUser?.roles?.has(UserxRole.SYSTEM_ADMIN);


    return (
            <div style={{textAlign: "center"}}>
                <NavbarComponent/>

                <h1 style={{
                    fontSize: 32,
                    fontWeight: 800,
                    marginBottom: 8,
                    color: "#e2e8f0"
                }}>
                    Raumklima Homepage
                </h1>



                <div className="widget-container">

                    {isEmployee && (
                        <Widget title={"Employee Dashboard"} route={"/employeedashboard"}/>
                    )}

                    {isManager && (
                        <Widget title={"Manager Dashboard"} route={"/managerdashboard"}/>
                    )}

                    {isDepartmentHead && (
                        <Widget title={"Company Dashboard"} route={"/companydashboard"}/>
                    )}

                    {isBuildingAdmin && (
                        <Widget title={"Building Admin Dashboard"} route={"/buildingadmindashboard"}/>
                    )}

                    {isSystemAdmin && (
                        <Widget title={"System Admin Dashboard"} route={"/systemadmindashboard"}/>
                    )}

                </div>

                <FooterComponent/>
            </div>
        );
};


export default HomePage;
