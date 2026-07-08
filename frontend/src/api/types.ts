// Auth
export interface LoginRequest {
  email: string;
  password: string;
}

export interface LoginResponse {
  accessToken: string;
  refreshToken: string;
}

export interface RegisterRequest {
  email: string;
  password: string;
}

// Application
export interface Application {
  id: string;
  name: string;
  description: string;
  status: 'ACTIVE' | 'DISABLED' | 'DELETED';
  defaultSender: string;
  preferredProvider: string;
  rateLimitPerHour: number;
  recipientRateLimitPerHour: number;
  maxRetryAttempts: number;
  retryBaseDelaySecs: number;
  retryBackoffMultiplier: number;
  createdAt: string;
  updatedAt: string;
}

export interface RegisterAppRequest {
  name: string;
  description?: string;
  defaultSender?: string;
}

export interface RegisterAppResponse {
  id: string;
  apiKey: string;
}

export interface AppConfigRequest {
  preferredProvider?: string;
  rateLimitPerHour?: number;
  recipientRateLimitPerHour?: number;
  maxRetryAttempts?: number;
  retryBaseDelaySecs?: number;
  retryBackoffMultiplier?: number;
}

// Metrics
export interface AppMetrics {
  totalNotifications: number;
  deliveredCount: number;
  failedCount: number;
  retryingCount: number;
  queuedCount: number;
  successRate: number;
  averageDeliveryTimeMs: number;
}

export interface DashboardOverview {
  applications: Application[];
  overview: {
    totalApplications: number;
    totalNotifications: number;
    deliveredCount: number;
    failedCount: number;
  };
  providerHealth: ProviderHealth[];
}

// Provider Health
export interface ProviderHealth {
  providerName: string;
  status: 'HEALTHY' | 'DEGRADED';
  successRate: number;
  successCount: number;
  totalCount: number;
}

// Audit
export interface AuditLog {
  id: string;
  applicationId: string | null;
  actorId: string;
  actorType: 'ADMIN' | 'SYSTEM';
  operationType: string;
  resourceType: string;
  resourceId: string;
  changeSummary: Record<string, unknown>;
  createdAt: string;
}

export interface AuditLogFilter {
  applicationId?: string;
  operationType?: string;
  from?: string;
  to?: string;
  page?: number;
  size?: number;
}

export interface PaginatedResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  page: number;
  size: number;
}

// Error Contract
export interface FieldError {
  field: string;
  reason: string;
}

export interface ApiError {
  error: {
    code: string;
    message: string;
    details?: { fields?: FieldError[] };
  };
  timestamp: string;
  requestId: string;
}

// Templates
export interface TemplateResponse {
  id: string;
  name: string;
  subject: string;
  body: string;
  version: number;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface CreateTemplateRequest {
  applicationId: string;
  name: string;
  subject: string;
  body: string;
}

export interface UpdateTemplateRequest {
  subject: string;
  body: string;
}

export interface PreviewRequest {
  variables: Record<string, string>;
}

export interface PreviewResponse {
  renderedSubject: string;
  renderedBody: string;
}

export interface StarterTemplate {
  id: string;
  label: string;
  description: string;
  subject: string;
  body: string;
}
