import axios from "axios";
import { getJWT } from "../../helpers/functions";

/**
 * Axios instance for authenticated backend calls.
 * Every request is sent to REACT_APP_API_URL with the stored JWT as a Bearer token.
 */
const apiClient = axios.create({ baseURL: process.env.REACT_APP_API_URL });

apiClient.interceptors.request.use((config) => {
  config.headers.Authorization = `Bearer ${getJWT()}`;
  return config;
});

export default apiClient;
