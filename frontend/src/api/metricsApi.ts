import client from './client';
import type { DashboardOverview, AppMetrics } from './types';

export async function getDashboard(): Promise<DashboardOverview> {
  const response = await client.get<DashboardOverview>('/api/admin/dashboard');
  return response.data;
}

export async function getAppMetrics(appId: string): Promise<AppMetrics> {
  const response = await client.get<AppMetrics>(`/api/admin/metrics/${appId}`);
  return response.data;
}
