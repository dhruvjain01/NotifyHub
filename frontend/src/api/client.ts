import axios from 'axios';
import type { AxiosError } from 'axios';
import type { ApiError, FieldError } from './types';

// --- Auth token integration (wired by Task 3.3 via setAuthTokenGetter) ---
export let getAccessToken: (() => string | null) | null = null;
export let onUnauthorized: (() => void) | null = null;

export function setAuthTokenGetter(getter: () => string | null): void {
  getAccessToken = getter;
}

export function setOnUnauthorized(handler: () => void): void {
  onUnauthorized = handler;
}

// --- Error parsing utility ---
export interface ParsedError {
  code: string;
  message: string;
  fields?: FieldError[];
}

export function parseErrorResponse(data: unknown): ParsedError {
  if (data && typeof data === 'object' && 'error' in data) {
    const apiError = data as ApiError;
    return {
      code: apiError.error.code,
      message: apiError.error.message,
      fields: apiError.error.details?.fields,
    };
  }
  return { code: 'UNKNOWN', message: 'An unexpected error occurred' };
}

// --- Axios instance ---
const client = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  timeout: 30000,
  headers: { 'Content-Type': 'application/json' },
});

// --- Request interceptor: attach Bearer token ---
client.interceptors.request.use((config) => {
  const token = getAccessToken?.();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

// --- Response error interceptor ---
client.interceptors.response.use(
  (response) => response,
  (error: AxiosError) => {
    // 401 Unauthorized — clear auth and redirect
    if (error.response?.status === 401) {
      onUnauthorized?.();
      return Promise.reject(
        parseErrorResponse(error.response.data)
      );
    }

    // Network error (no response received)
    if (!error.response) {
      const networkError: ParsedError = {
        code: 'NETWORK_ERROR',
        message: 'Connection problem. Please check your network.',
      };
      return Promise.reject(networkError);
    }

    // All other errors — parse backend error contract
    const parsed = parseErrorResponse(error.response.data);
    return Promise.reject(parsed);
  }
);

export default client;
