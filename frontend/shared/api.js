import axios from "axios";
import { createSimulationAdapter } from "../../simulation/src/mock-api.js";

const TOKEN_KEY = "parcelflow-access-token";

export const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || "http://localhost:8088",
  timeout: 10000,
  headers: { "Content-Type": "application/json" },
});

// Real deployments use the HTTP backend. GitHub Pages sets VITE_SIMULATION=true.
if (import.meta.env.VITE_SIMULATION === "true") {
  api.defaults.adapter = createSimulationAdapter();
}

api.interceptors.request.use((config) => {
  const token = sessionStorage.getItem(TOKEN_KEY);
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

export function saveToken(token) {
  sessionStorage.setItem(TOKEN_KEY, token);
}

export function clearToken() {
  sessionStorage.removeItem(TOKEN_KEY);
}

export function hasToken() {
  return Boolean(sessionStorage.getItem(TOKEN_KEY));
}

export function getErrorMessage(error) {
  return error?.response?.data?.message || error?.message || "The request could not be completed.";
}
