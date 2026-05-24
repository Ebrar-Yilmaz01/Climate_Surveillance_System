import axios from "axios";

import {
    BEARER_TOKEN_LOCAL_STORAGE_KEY
} from "../config/config";

const api = axios.create({

    baseURL: "http://localhost:8080/api",

});

api.interceptors.request.use((config) => {

    const token =
        localStorage.getItem(
            BEARER_TOKEN_LOCAL_STORAGE_KEY
        );

    if (token) {

        config.headers.Authorization =
            `Bearer ${token}`;
    }

    return config;
});

export default api;