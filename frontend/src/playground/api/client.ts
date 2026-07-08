import axios from 'axios';
import type { AxiosInstance } from 'axios';

/**
 * Creates a dedicated Axios instance for playground API calls.
 * Authenticates via X-API-Key header (no Bearer token).
 */
export function createPlaygroundClient(apiKey: string): AxiosInstance {
  const instance = axios.create({
    baseURL: import.meta.env.VITE_API_BASE_URL,
    timeout: 30000,
    headers: {
      'X-API-Key': apiKey,
      'Content-Type': 'application/json',
    },
  });

  return instance;
}
