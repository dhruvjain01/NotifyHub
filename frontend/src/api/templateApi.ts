import client from './client';
import type {
  TemplateResponse,
  CreateTemplateRequest,
  UpdateTemplateRequest,
  PreviewResponse,
} from './types';

export async function listTemplates(applicationId: string): Promise<TemplateResponse[]> {
  const response = await client.get<TemplateResponse[]>('/api/admin/templates', {
    params: { applicationId },
  });
  return response.data;
}

export async function getTemplate(id: string): Promise<TemplateResponse> {
  const response = await client.get<TemplateResponse>(`/api/admin/templates/${id}`);
  return response.data;
}

export async function getTemplateVersions(id: string): Promise<TemplateResponse[]> {
  const response = await client.get<TemplateResponse[]>(`/api/admin/templates/${id}/versions`);
  return response.data;
}

export async function createTemplate(data: CreateTemplateRequest): Promise<TemplateResponse> {
  const response = await client.post<TemplateResponse>('/api/admin/templates', data);
  return response.data;
}

export async function updateTemplate(id: string, data: UpdateTemplateRequest): Promise<TemplateResponse> {
  const response = await client.put<TemplateResponse>(`/api/admin/templates/${id}`, data);
  return response.data;
}

export async function deleteTemplate(id: string): Promise<void> {
  await client.delete(`/api/admin/templates/${id}`);
}

export async function previewTemplate(id: string, variables: Record<string, string>): Promise<PreviewResponse> {
  const response = await client.post<PreviewResponse>(`/api/admin/templates/${id}/preview`, { variables });
  return response.data;
}
