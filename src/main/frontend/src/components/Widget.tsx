import React from "react"
import { useNavigate } from "react-router-dom";
import NavbarComponent from "./NavbarComponent";
import { FooterComponent} from "./FooterComponent";

function Widget( {title, route }: { title: string, route: string}){
    const navigate = useNavigate();

    return (
        <div className="widget" onClick={() => navigate(route)}>
            <h2>{title}</h2>
        </div>
    );
}

export default Widget;
