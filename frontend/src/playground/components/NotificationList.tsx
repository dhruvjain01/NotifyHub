import { useState, useCallback } from 'react';
import { Table, TableHeader, TableBody, TableRow, TableHead, TableCell } from '@/components/ui/Table';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { CurlDisplay } from './CurlDisplay';
import { ResponsePanel } from './ResponsePanel';
import { usePlayground } from '../context/PlaygroundContext';
import { createPlaygroundClient } from '../api/client';
import { generateCurl } from '../utils/curlGenerator';
import type { NotificationResponse, NotificationStatus, ApiCallResult } from '../api/types';
import { STATUS_COLORS } from '../api/types';

interface NotificationListProps {
  onSelectNotification?: (id: string) => void;
  onCancel?: (id: string) => void;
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

/**
 * Table component displaying a paginated list of notifications fetched from GET /api/v1/notifications.
 * Shows curl command and response, supports row click for detail view and cancel action on QUEUED/SCHEDULED items.
 * Validates: Requirements 6.1, 6.2, 6.3, 6.4, 6.5, 6.6, 6.7, 9.1
 */
export function NotificationList({ onSelectNotification, onCancel }: NotificationListProps) {
  const { apiKey } = usePlayground();

  const [notifications, setNotifications] = useState<NotificationResponse[]>([]);
  const [page, setPage] = useState(1);
  const [pageSize] = useState(10);
  const [apiCall, setApiCall] = useState<ApiCallResult>({
    curl: '',
    response: null,
    error: null,
    loading: false,
  });
  const [cancelCall, setCancelCall] = useState<ApiCallResult>({
    curl: '',
    response: null,
    error: null,
    loading: false,
  });

  const fetchNotifications = useCallback(
    async (targetPage: number) => {
      if (!apiKey) return;

      const client = createPlaygroundClient(apiKey);
      const baseUrl = import.meta.env.VITE_API_BASE_URL || '';
      const url = `${baseUrl}/api/v1/notifications?page=${targetPage}&size=${pageSize}`;

      const curlRequest = {
        method: 'GET' as const,
        url,
        headers: {
          'X-API-Key': apiKey,
          'Content-Type': 'application/json',
        },
      };

      const curl = generateCurl(curlRequest);

      setApiCall({ curl, response: null, error: null, loading: true });

      try {
        const response = await client.get('/api/v1/notifications', {
          params: { page: targetPage, size: pageSize },
        });
        setNotifications(response.data);
        setApiCall({ curl, response: response.data, error: null, loading: false });
        setPage(targetPage);
      } catch (err: unknown) {
        const errorData =
          err && typeof err === 'object' && 'response' in err
            ? (err as { response?: { data?: unknown } }).response?.data ?? err
            : err;
        setNotifications([]);
        setApiCall({ curl, response: null, error: errorData, loading: false });
      }
    },
    [apiKey, pageSize]
  );

  const handleFetch = useCallback(() => {
    fetchNotifications(page);
  }, [fetchNotifications, page]);

  const handlePrevPage = useCallback(() => {
    if (page > 1) {
      fetchNotifications(page - 1);
    }
  }, [fetchNotifications, page]);

  const handleNextPage = useCallback(() => {
    fetchNotifications(page + 1);
  }, [fetchNotifications, page]);

  const handleRowClick = useCallback(
    (id: string) => {
      onSelectNotification?.(id);
    },
    [onSelectNotification]
  );

  const handleCancelNotification = useCallback(
    async (e: React.MouseEvent, id: string) => {
      e.stopPropagation();
      if (!apiKey) return;

      const client = createPlaygroundClient(apiKey);
      const baseUrl = import.meta.env.VITE_API_BASE_URL || '';
      const url = `${baseUrl}/api/v1/notifications/${id}/cancel`;

      const curlRequest = {
        method: 'POST' as const,
        url,
        headers: {
          'X-API-Key': apiKey,
          'Content-Type': 'application/json',
        },
      };

      const curl = generateCurl(curlRequest);
      setCancelCall({ curl, response: null, error: null, loading: true });

      try {
        const response = await client.post(`/api/v1/notifications/${id}/cancel`);
        setCancelCall({ curl, response: response.data, error: null, loading: false });

        // Update the notification status to CANCELLED in local state
        setNotifications((prev) =>
          prev.map((n) => (n.id === id ? { ...n, status: 'CANCELLED' as NotificationStatus } : n))
        );

        // Notify parent if callback provided
        onCancel?.(id);
      } catch (err: unknown) {
        const errorData =
          err && typeof err === 'object' && 'response' in err
            ? (err as { response?: { data?: unknown } }).response?.data ?? err
            : err;
        setCancelCall({ curl, response: null, error: errorData, loading: false });
      }
    },
    [apiKey, onCancel]
  );

  const isCancellable = (status: NotificationStatus): boolean => {
    return status === 'QUEUED' || (status as string) === 'SCHEDULED';
  };

  const formatTimestamp = (iso: string): string => {
    try {
      return new Date(iso).toLocaleString();
    } catch {
      return iso;
    }
  };

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between">
        <h3 className="text-lg font-medium text-gray-900 dark:text-gray-100">
          List Notifications
        </h3>
        <Button onClick={handleFetch} loading={apiCall.loading} size="sm">
          Fetch
        </Button>
      </div>

      <Table loading={apiCall.loading}>
        <TableHeader>
          <TableRow>
            <TableHead>ID</TableHead>
            <TableHead>Status</TableHead>
            <TableHead>Priority</TableHead>
            <TableHead>Scheduled At</TableHead>
            <TableHead>Created</TableHead>
            <TableHead>Actions</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {notifications.length === 0 && !apiCall.loading ? (
            <TableRow>
              <TableCell colSpan={6}>
                <p className="text-center text-sm text-gray-500 dark:text-gray-400">
                  No notifications found. Click "Fetch" to load notifications.
                </p>
              </TableCell>
            </TableRow>
          ) : (
            notifications.map((notification) => (
              <TableRow
                key={notification.id}
                onClick={() => handleRowClick(notification.id)}
                className="cursor-pointer"
              >
                <TableCell>
                  <span className="font-mono text-xs">{notification.id}</span>
                </TableCell>
                <TableCell>
                  <Badge variant={getStatusBadgeVariant(notification.status)}>
                    {notification.status}
                  </Badge>
                </TableCell>
                <TableCell>{notification.priority}</TableCell>
                <TableCell>
                  {notification.scheduledAt
                    ? formatTimestamp(notification.scheduledAt)
                    : '—'}
                </TableCell>
                <TableCell>{formatTimestamp(notification.createdAt)}</TableCell>
                <TableCell>
                  {isCancellable(notification.status) && (
                    <Button
                      variant="danger"
                      size="sm"
                      onClick={(e) => handleCancelNotification(e, notification.id)}
                      aria-label={`Cancel notification ${notification.id}`}
                    >
                      Cancel
                    </Button>
                  )}
                </TableCell>
              </TableRow>
            ))
          )}
        </TableBody>
      </Table>

      {/* Pagination Controls */}
      <div className="flex items-center justify-between">
        <Button
          variant="secondary"
          size="sm"
          onClick={handlePrevPage}
          disabled={page <= 1}
        >
          Previous
        </Button>
        <span className="text-sm text-gray-600 dark:text-gray-400">
          Page {page}
        </span>
        <Button
          variant="secondary"
          size="sm"
          onClick={handleNextPage}
          disabled={notifications.length < pageSize}
        >
          Next
        </Button>
      </div>

      {/* Curl Display */}
      {apiCall.curl && <CurlDisplay curl={apiCall.curl} />}

      {/* Response Panel */}
      <ResponsePanel response={apiCall.response} error={apiCall.error} />

      {/* Cancel Curl Display */}
      {cancelCall.curl && (
        <>
          <h4 className="text-sm font-medium text-gray-700 dark:text-gray-300 mt-4">
            Cancel Request
          </h4>
          <CurlDisplay curl={cancelCall.curl} />
          <ResponsePanel response={cancelCall.response} error={cancelCall.error} />
        </>
      )}
    </div>
  );
}
