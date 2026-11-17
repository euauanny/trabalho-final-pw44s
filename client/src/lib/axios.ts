import axios from "axios";
export const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || "http://localhost:8080",
});
api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401 && error.config?.url !== "/login") {
      localStorage.removeItem("token");
      localStorage.removeItem("user");
      delete api.defaults.headers.common.Authorization;
      window.dispatchEvent(new Event("auth-session-expired"));
    }
    return Promise.reject(error);
  },
);

export function getApiError(error: unknown): {
  response?: { status: number; data: object };
} {
  return axios.isAxiosError<object>(error) ? error : {};
}
