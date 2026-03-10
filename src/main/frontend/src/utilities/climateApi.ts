import axios, { AxiosResponse } from "axios";

const BASE_URL = process.env.REACT_APP_API_URL || "http://localhost:8080/api";

// ── Types ─────────────────────────────────────────────────────────────────────

export type RoomStatus = "ok" | "warning" | "critical";
export type SensorType = "temperature" | "humidity" | "airQuality";

export interface SensorReadings {
  temperature: number;
  humidity: number;
  airQuality: number;
}

export interface Threshold {
  min: number;
  max: number;
}

export interface Thresholds {
  temperature: Threshold;
  humidity: Threshold;
  airQuality: Threshold;
}

export interface Room {
  id: number;
  name: string;
  floor: number;
  capacity: number;
  sensors: SensorReadings;
  status: RoomStatus;
  thresholds?: Thresholds;
}

export interface SensorDataPoint {
  time: string;
  value: number;
}

export interface SensorHistoryParams {
  from: string;
  to: string;
  type?: SensorType;
}

export interface Alert {
  id: number;
  roomName: string;
  type: SensorType;
  message: string;
  time: string;
}

// ── Axios instance ────────────────────────────────────────────────────────────

const api = axios.create({
  baseURL: BASE_URL,
  headers: { "Content-Type": "application/json" },
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem("token");
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

// ── Rooms ─────────────────────────────────────────────────────────────────────

export const getAllRooms = (): Promise<AxiosResponse<Room[]>> =>
  api.get("/rooms");

export const getRoomById = (id: number): Promise<AxiosResponse<Room>> =>
  api.get(`/rooms/${id}`);

export const createRoom = (room: Omit<Room, "id">): Promise<AxiosResponse<Room>> =>
  api.post("/rooms", room);

export const updateRoom = (id: number, room: Partial<Room>): Promise<AxiosResponse<Room>> =>
  api.put(`/rooms/${id}`, room);

export const deleteRoom = (id: number): Promise<AxiosResponse<void>> =>
  api.delete(`/rooms/${id}`);

// ── Sensor readings ───────────────────────────────────────────────────────────

export const getSensorReadings = (roomId: number): Promise<AxiosResponse<SensorReadings>> =>
  api.get(`/rooms/${roomId}/sensors`);

export const getSensorHistory = (
  roomId: number,
  params: SensorHistoryParams
): Promise<AxiosResponse<Record<SensorType, SensorDataPoint[]>>> =>
  api.get(`/rooms/${roomId}/sensors/history`, { params });

// ── Thresholds ────────────────────────────────────────────────────────────────

export const getThresholds = (roomId: number): Promise<AxiosResponse<Thresholds>> =>
  api.get(`/rooms/${roomId}/thresholds`);

export const saveThresholds = (
  roomId: number,
  thresholds: Thresholds
): Promise<AxiosResponse<Thresholds>> =>
  api.put(`/rooms/${roomId}/thresholds`, thresholds);

// ── Alerts ────────────────────────────────────────────────────────────────────

export const getAlerts = (roomId?: number): Promise<AxiosResponse<Alert[]>> =>
  api.get("/alerts", { params: roomId ? { roomId } : {} });

export const acknowledgeAlert = (alertId: number): Promise<AxiosResponse<void>> =>
  api.put(`/alerts/${alertId}/acknowledge`);

export const deleteAlert = (alertId: number): Promise<AxiosResponse<void>> =>
  api.delete(`/alerts/${alertId}`);

export default api;