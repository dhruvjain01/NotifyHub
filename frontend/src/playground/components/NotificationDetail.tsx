import { useState, useEffect, useCallback } from 'react';
import { ArrowLeft } from 'lucide-react';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { CurlDisplay } from './CurlDisplay';
import { ResponsePanel } from './ResponsePanel';
import { usePlayground } from '../context/PlaygroundContext';
import { createPlaygroundClient } from '../api/client';
import { generateCurl } from '../utils/curlGenerator';
import type {
  NotificationDetailResponse,
  NotificationExecutionResponse,
  NotificationStatus,
  ApiCallResult,
} from '../api/types';
import { STATUS_COLORS } from '../api/types';

interface NotificationDetailProps {
  notificationId: string;
  onBack?: () => void;
}

type BadgeVariant = 'success' | 'warning' | 'danger' | 'neutral';

const STATUS_BADGE_VARIANT: Record<string, BadgeVariant> = {
  gray: 'neutral',
  blue: 'neutral',
  green: 'success',
  red: 'danger',
  yellow: 'warning',
};

function getStatusBadgeVariant(status: NotificationStatus): BadgeVariant {
  const color = STATUS_COLORS[status];
  return STATUS_BADGE_VARIANT[color] ?? 'neutral';
}

function formatTimestamp(iso: string): string {
  try {
    return new Date(iso).toLocaleString();
  } catch {
    return iso;
  }
}

// --- ExecutionTimeline Sub-Component ---

interface ExecutionTimelineProps {
  history: NotificationExecutionResponse[];
}

/**
 * Vertical timeline rendering execution history entries.
 * Each item shows: attemptNumber, stepReached, outcome, providerUsed, executedAt, failureReason.
 * Validates: Requirements 8.2
 */
export function ExecutionTimeline({ history }: ExecutionTimelineProps) {
  if (history.length === 0) {
    return (
      <p className="text-sm text-gray-500 dark:text-gray-400">
        No execution history available.
      </p>
    );
  }

  return (
    <div className="relative ml-4">
      {/* Vertical line */}
      <div className="absolute left-2 top-2 bottom-2 w-0.5 bg-gray-300 dark:bg-gray-600" />

      <div className="space-y-4">
        {history.map((entry, index) => (
          <div key={index} className="relative flex items-start gap-4 pl-6">
            {/* Timeline dot */}
            <div
              className={`absolute left-0 top-2 h-4 w-4 rounded-full border-2 ${
                entry.outcome === 'SUCCESS'
                  ? 'border-green-500 bg-green-100 dark:bg-green-900/50'
                  : entry.outcome === 'FAILURE'
                    ? 'border-red-500 bg-red-100 dark:bg-red-900/50'
                    : 'border-gray-400 bg-gray-100 dark:bg-gray-700'
              }`}
            />

            {/* Entry content */}
            <div className="flex-1 rounded-lg border border-gray-200 bg-white p-3 dark:border-gray-700 dark:bg-gray-800">
              <div className="flex items-center justify-between">
                <span className="text-sm font-medium text-gray-900 dark:text-gray-100">
                  Attempt #{entry.attemptNumber}
                </span>
                <span className="text-xs text-gray-500 dark:text-gray-400">
                  {formatTimestamp(entry.executedAt)}
                </span>
              </div>

              <div className="mt-2 grid grid-cols-2 gap-2 text-sm">
                <div>
                  <span className="text-gray-500 dark:text-gray-400">Step: </span>
                  <span className="text-gray-900 dark:text-gray-100">{entry.stepReached}</span>
                </div>
                <div>
                  <span className="text-gray-500 dark:text-gray-400">Outcome: </span>
                  <span
                    className={
                      entry.outcome === 'SUCCESS'
                        ? 'font-medium text-green-600 dark:text-green-400'
                        : entry.outcome === 'FAILURE'
                          ? 'font-medium text-red-600 dark:text-red-400'
                          : 'text-gray-900 dark:text-gray-100'
                    }
                  >
                    {entry.outcome}
                  </span>
                </div>
                <div>
                  <span className="text-gray-500 dark:text-gray-400">Provider: </span>
                  <span className="text-gray-900 dark:text-gray-100">{entry.providerUsed}</span>
                </div>
              </div>

              {entry.failureReason && (
                <div className="mt-2 rounded bg-red-50 p-2 text-sm text-red-700 dark:bg-red-900/20 dark:text-red-300">
                  {entry.failureReason}
                </div>
              )}
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}

// --- NotificationDetail Main Component ---

/**
 * Displays full notification details and execution history timeline.
 * Fetches from GET /api/v1/notifications/{id} and GET /api/v1/notifications/{id}/history.
 * Validates: Requirements 7.1, 7.2, 7.3, 7.4, 7.5, 8.1, 8.2, 8.3, 8.4, 8.5
 */
export function NotificationDetail({ notificationId, onBack }: NotificationDetailProps) {
  const { apiKey } = usePlayground();

  const [detail, setDetail] = useState<NotificationDetailResponse | null>(null);
  const [history, setHistory] = useState<NotificationExecutionResponse[]>([]);

  const [detailApiCall, setDetailApiCall] = useState<ApiCallResult>({
    curl: '',
    response: null,
    error: null,
    loading: false,
  });

  const [historyApiCall, setHistoryApiCall] = useState<ApiCallResult>({
    curl: '',
    response: null,
    error: null,
    loading: false,
  });

  const fetchDetail = useCallback(async () => {
    if (!apiKey) return;

    const client = createPlaygroundClient(apiKey);
    const baseUrl = import.meta.env.VITE_API_BASE_URL || '';
    const url = `${baseUrl}/api/v1/notifications/${notificationId}`;

    const curlRequest = {
      method: 'GET' as const,
      url,
      headers: {
        'X-API-Key': apiKey,
        'Content-Type': 'application/json',
      },
    };

    const curl = generateCurl(curlRequest);
    setDetailApiCall({ curl, response: null, error: null, loading: true });

    try {
      const response = await client.get(`/api/v1/notifications/${notificationId}`);
      setDetail(response.data);
      setDetailApiCall({ curl, response: response.data, error: null, loading: false });
    } catch (err: unknown) {
      const errorData =
        err && typeof err === 'object' && 'response' in err
          ? (err as { response?: { data?: unknown } }).response?.data ?? err
          : err;
      setDetail(null);
      setDetailApiCall({ curl, response: null, error: errorData, loading: false });
    }
  }, [apiKey, notificationId]);

  const fetchHistory = useCallback(async () => {
    if (!apiKey) return;

    const client = createPlaygroundClient(apiKey);
    const baseUrl = import.meta.env.VITE_API_BASE_URL || '';
    const url = `${baseUrl}/api/v1/notifications/${notificationId}/history`;

    const curlRequest = {
      method: 'GET' as const,
      url,
      headers: {
        'X-API-Key': apiKey,
        'Content-Type': 'application/json',
      },
    };

    const curl = generateCurl(curlRequest);
    setHistoryApiCall({ curl, response: null, error: null, loading: true });

    try {
      const response = await client.get(`/api/v1/notifications/${notificationId}/history`);
      setHistory(response.data);
      setHistoryApiCall({ curl, response: response.data, error: null, loading: false });
    } catch (err: unknown) {
      const errorData =
        err && typeof err === 'object' && 'response' in err
          ? (err as { response?: { data?: unknown } }).response?.data ?? err
          : err;
      setHistory([]);
      setHistoryApiCall({ curl, response: null, error: errorData, loading: false });
    }
  }, [apiKey, notificationId]);

  useEffect(() => {
    fetchDetail();
    fetchHistory();
  }, [fetchDetail, fetchHistory]);

  return (
    <div className="space-y-6">
      {/* Header with back button */}
      <div className="flex items-center gap-3">
        {onBack && (
          <Button variant="ghost" size="sm" onClick={onBack} aria-label="Back to list">
            <ArrowLeft className="h-4 w-4" />
          </Button>
        )}
        <h3 className="text-lg font-medium text-gray-900 dark:text-gray-100">
          Notification Detail
        </h3>
        {detail && (
          <Badge variant={getStatusBadgeVariant(detail.status)}>
            {detail.status}
          </Badge>
        )}
      </div>

      {/* Detail Section */}
      {detail && (
        <div className="rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-700 dark:bg-gray-800">
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <DetailField label="ID" value={detail.id} mono />
            <DetailField label="Status" value={detail.status} />
            <DetailField label="Recipient" value={detail.recipient} />
            <DetailField label="Priority" value={detail.priority} />
            <DetailField label="Template ID" value={detail.templateId} mono />
            <DetailField label="Template Version" value={String(detail.templateVersion)} />
            <DetailField label="Created" value={formatTimestamp(detail.createdAt)} />
            <DetailField label="Updated" value={formatTimestamp(detail.updatedAt)} />
            <DetailField
              label="Scheduled At"
              value={detail.scheduledAt ? formatTimestamp(detail.scheduledAt) : '—'}
            />
            <DetailField
              label="Idempotency Key"
              value={detail.idempotencyKey ?? '—'}
              mono
            />
            <DetailField label="Attempt Count" value={String(detail.attemptCount)} />
            <DetailField
              label="Next Retry At"
              value={detail.nextRetryAt ? formatTimestamp(detail.nextRetryAt) : '—'}
            />
          </div>

          {/* Variables */}
          {detail.variables && Object.keys(detail.variables).length > 0 && (
            <div className="mt-4">
              <span className="text-sm font-medium text-gray-700 dark:text-gray-300">
                Variables
              </span>
              <div className="mt-1 rounded border border-gray-200 bg-gray-50 p-3 dark:border-gray-700 dark:bg-gray-900">
                <dl className="grid grid-cols-1 gap-1 sm:grid-cols-2">
                  {Object.entries(detail.variables).map(([key, value]) => (
                    <div key={key} className="flex gap-2 text-sm">
                      <dt className="font-mono text-gray-500 dark:text-gray-400">{key}:</dt>
                      <dd className="text-gray-900 dark:text-gray-100">{value}</dd>
                    </div>
                  ))}
                </dl>
              </div>
            </div>
          )}
        </div>
      )}

      {/* Detail Curl & Response */}
      <div className="space-y-3">
        <h4 className="text-sm font-medium text-gray-700 dark:text-gray-300">
          Detail Request
        </h4>
        {detailApiCall.curl && <CurlDisplay curl={detailApiCall.curl} />}
        <ResponsePanel response={detailApiCall.response} error={detailApiCall.error} />
      </div>

      {/* Execution History Section */}
      <div className="space-y-3">
        <h4 className="text-sm font-medium text-gray-700 dark:text-gray-300">
          Execution History
        </h4>
        <ExecutionTimeline history={history} />
      </div>

      {/* History Curl & Response */}
      <div className="space-y-3">
        <h4 className="text-sm font-medium text-gray-700 dark:text-gray-300">
          History Request
        </h4>
        {historyApiCall.curl && <CurlDisplay curl={historyApiCall.curl} />}
        <ResponsePanel response={historyApiCall.response} error={historyApiCall.error} />
      </div>
    </div>
  );
}

// --- Helper Components ---

interface DetailFieldProps {
  label: string;
  value: string;
  mono?: boolean;
}

function DetailField({ label, value, mono }: DetailFieldProps) {
  return (
    <div>
      <dt className="text-xs text-gray-500 dark:text-gray-400">{label}</dt>
      <dd className={`mt-0.5 text-sm text-gray-900 dark:text-gray-100 ${mono ? 'font-mono' : ''}`}>
        {value}
      </dd>
    </div>
  );
}
