import client from './client';
import type { AuditLog, AuditLogFilter, PaginatedResponse } from './types';

export async function getAuditLogs(filters?: AuditLogFilter): Promise<PaginatedResponse<AuditLog>> {
  const response = await client.get<PaginatedResponse<AuditLog>>('/api/admin/audit', {
    params: filters,
  });
  return response.data;
}
