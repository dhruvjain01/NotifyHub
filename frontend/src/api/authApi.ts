import client from './client';
import type { LoginRequest, LoginResponse, RegisterRequest } from './types';

export async function login(credentials: LoginRequest): Promise<LoginResponse> {
  const response = await client.post<LoginResponse>('/api/admin/auth/login', credentials);
  return response.data;
}

export async function register(credentials: RegisterRequest): Promise<LoginResponse> {
  const response = await client.post<LoginResponse>('/api/admin/auth/register', credentials);
  return response.data;
}

export async function refresh(refreshToken: string): Promise<LoginResponse> {
  const response = await client.post<LoginResponse>('/api/admin/auth/refresh', { refreshToken });
  return response.data;
}
