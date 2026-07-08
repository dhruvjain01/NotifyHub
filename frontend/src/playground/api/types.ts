import type { Application, TemplateResponse } from '../../api/types';

// Matches backend NotificationStatus enum
export type NotificationStatus =
  | 'CREATED'
  | 'VALIDATED'
  | 'QUEUED'
  | 'PROCESSING'
  | 'DELIVERED'
  | 'FAILED'
  | 'RETRYING'
  | 'CANCELLED';

export type NotificationPriority = 'LOW' | 'NORMAL' | 'HIGH' | 'URGENT';

// POST /api/v1/notifications request body
export interface SubmitNotificationRequest {
  recipient: string;
  templateName: string;
  variables: Record<string, string>;
  priority?: NotificationPriority;
  scheduledAt?: string; // ISO-8601
  idempotencyKey?: string;
}

// POST /api/v1/notifications response (201)
export interface NotificationResponse {
  id: string;
  status: NotificationStatus;
  priority: NotificationPriority;
  scheduledAt: string | null;
  createdAt: string;
}

// GET /api/v1/notifications/:id response
export interface NotificationDetailResponse {
  id: string;
  applicationId: string;
  templateId: string;
  templateVersion: number;
  recipient: string;
  variables: Record<string, string>;
  status: NotificationStatus;
  priority: NotificationPriority;
  scheduledAt: string | null;
  idempotencyKey: string | null;
  attemptCount: number;
  nextRetryAt: string | null;
  createdAt: string;
  updatedAt: string;
}

// POST /api/v1/notifications/dry-run response
export interface DryRunResponse {
  renderedSubject: string;
  renderedBody: string;
  senderAddress: string;
}

// GET /api/v1/notifications/:id/history response item
export interface NotificationExecutionResponse {
  attemptNumber: number;
  stepReached: string;
  outcome: string;
  failureReason: string | null;
  providerUsed: string;
  executedAt: string;
}

// GET /api/v1/notifications response (list)
export type NotificationListResponse = NotificationResponse[];

// POST /api/v1/notifications/batch response (202)
export interface BatchResponse {
  batchId: string;
  totalRecipients: number;
  accepted: number;
  rejected: number;
  status: string;
  createdAt: string;
}

// Curl generator input
export interface CurlRequest {
  method: 'GET' | 'POST';
  url: string;
  headers: Record<string, string>;
  body?: unknown;
}

// Explorer request/response tracking
export interface ApiCallResult {
  curl: string;
  response: unknown | null;
  error: unknown | null;
  loading: boolean;
}

// Status badge color map
export const STATUS_COLORS: Record<NotificationStatus, string> = {
  CREATED: 'gray',
  VALIDATED: 'gray',
  QUEUED: 'gray',
  PROCESSING: 'blue',
  DELIVERED: 'green',
  FAILED: 'red',
  RETRYING: 'yellow',
  CANCELLED: 'gray',
};

// Playground shared state
export interface PlaygroundState {
  selectedApp: Application | null;
  apiKey: string | null;
  selectedTemplate: TemplateResponse | null;
}

export interface PlaygroundContextValue extends PlaygroundState {
  setSelectedApp: (app: Application | null) => void;
  setApiKey: (key: string | null) => void;
  setSelectedTemplate: (template: TemplateResponse | null) => void;
  isReady: boolean;
}
