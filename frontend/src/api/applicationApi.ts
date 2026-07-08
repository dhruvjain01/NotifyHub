import client from './client';
import type {
  Application,
  RegisterAppRequest,
  RegisterAppResponse,
  AppConfigRequest,
} from './types';

export async function listApplications(): Promise<Application[]> {
  const response = await client.get<Application[]>('/api/admin/applications');
  return response.data;
}

export async function getApplication(id: string): Promise<Application> {
  const response = await client.get<Application>(`/api/admin/applications/${id}`);
  return response.data;
}

export async function registerApplication(data: RegisterAppRequest): Promise<RegisterAppResponse> {
  const response = await client.post<RegisterAppResponse>('/api/admin/applications', data);
  return response.data;
}

export async function enableApplication(id: string): Promise<Application> {
  const response = await client.put<Application>(`/api/admin/applications/${id}/enable`);
  return response.data;
}

export async function disableApplication(id: string): Promise<Application> {
  const response = await client.put<Application>(`/api/admin/applications/${id}/disable`);
  return response.data;
}

export async function rotateKey(id: string): Promise<{ apiKey: string }> {
  const response = await client.put<{ apiKey: string }>(`/api/admin/applications/${id}/rotate-key`);
  return response.data;
}

export async function updateConfig(id: string, config: AppConfigRequest): Promise<Application> {
  const response = await client.put<Application>(`/api/admin/applications/${id}/config`, config);
  return response.data;
}
