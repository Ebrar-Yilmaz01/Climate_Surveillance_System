import axios from "axios";

export function sendSignal() {
    return axios.post("http://localhost:8080/api/signal");
}