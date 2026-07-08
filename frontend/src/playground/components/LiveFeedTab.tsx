import { useState, useEffect, useRef, useCallback } from 'react';
import { Badge } from '@/components/ui/Badge';
import { usePlayground } from '../context/PlaygroundContext';
import { createPlaygroundClient } from '../api/client';
import type { NotificationResponse, NotificationStatus } from '../api/types';
import { STATUS_COLORS } from '../api/types';

interface LiveFeedTabProps {
  isActive: boolean;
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
 * Filters notifications to only those created within the last 15 minutes,
 * sorted by createdAt descending (most recent first).
 *
 * Exported separately for property-based testing.
 */
export function filterRecentNotifications(
  notifications: NotificationResponse[],
  now?: Date
): NotificationResponse[] {
  const currentTime = now ?? new Date();
  const fifteenMinutesAgo = new Date(currentTime.getTime() - 60 * 60 * 1000);

  return notifications
    .filter((n) => new Date(n.createdAt) >= fifteenMinutesAgo)
    .sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime());
}

/**
 * Detects notification IDs whose status changed between two consecutive poll results.
 *
 * Exported separately for property-based testing.
 */
export function detectStatusChanges(
  prev: NotificationResponse[],
  current: NotificationResponse[]
): Set<string> {
  const prevMap = new Map<string, NotificationStatus>();
  for (const n of prev) {
    prevMap.set(n.id, n.status);
  }

  const changed = new Set<string>();
  for (const n of current) {
    const prevStatus = prevMap.get(n.id);
    if (prevStatus !== undefined && prevStatus !== n.status) {
      changed.add(n.id);
    }
  }

  return changed;
}

/**
 * Live Feed Tab that polls GET /api/v1/notifications every 5 seconds.
 * Displays recent notifications (last 15 minutes), highlights status changes,
 * and pauses polling when inactive.
 *
 * Validates: Requirements 10.1, 10.2, 10.3, 10.4, 10.5, 10.6, 10.7, 2.5
 */
export function LiveFeedTab({ isActive }: LiveFeedTabProps) {
  const { isReady, apiKey } = usePlayground();

  const [notifications, setNotifications] = useState<NotificationResponse[]>([]);
  const [highlightedIds, setHighlightedIds] = useState<Set<string>>(new Set());
  const [pollError, setPollError] = useState<string | null>(null);

  const prevNotificationsRef = useRef<NotificationResponse[]>([]);
  const highlightTimersRef = useRef<Map<string, ReturnType<typeof setTimeout>>>(new Map());

  // Clear highlight timers on unmount
  useEffect(() => {
    return () => {
      highlightTimersRef.current.forEach((timer) => clearTimeout(timer));
      highlightTimersRef.current.clear();
    };
  }, []);

  const addHighlight = useCallback((id: string) => {
    setHighlightedIds((prev) => new Set([...prev, id]));

    // Clear any existing timer for this ID
    const existing = highlightTimersRef.current.get(id);
    if (existing) clearTimeout(existing);

    // Remove highlight after 3 seconds
    const timer = setTimeout(() => {
      setHighlightedIds((prev) => {
        const next = new Set(prev);
        next.delete(id);
        return next;
      });
      highlightTimersRef.current.delete(id);
    }, 3000);

    highlightTimersRef.current.set(id, timer);
  }, []);

  // Polling effect
  useEffect(() => {
    if (!isActive || !isReady || !apiKey) return;

    const fetchNotifications = async () => {
      try {
        const client = createPlaygroundClient(apiKey);
        const response = await client.get<NotificationResponse[]>('/api/v1/notifications');
        const filtered = filterRecentNotifications(response.data);

        // Detect status changes
        const changed = detectStatusChanges(prevNotificationsRef.current, filtered);
        changed.forEach((id) => addHighlight(id));

        prevNotificationsRef.current = filtered;
        setNotifications(filtered);
        setPollError(null);
      } catch {
        setPollError('Poll failed — retrying...');
      }
    };

    // Immediate fetch on activation
    fetchNotifications();

    const interval = setInterval(fetchNotifications, 5000);
    return () => clearInterval(interval);
  }, [isActive, isReady, apiKey, addHighlight]);

  // Reset previous notifications when becoming inactive to get a fresh comparison on re-activation
  useEffect(() => {
    if (!isActive) {
      prevNotificationsRef.current = [];
    }
  }, [isActive]);

  if (!isReady) {
    return (
      <div className="flex flex-col items-center justify-center rounded-lg border border-gray-200 bg-gray-50 p-12 dark:border-gray-700 dark:bg-gray-800">
        <p className="text-sm text-gray-600 dark:text-gray-400">
          Complete setup first — select an application in the Setup tab to enable the live feed.
        </p>
      </div>
    );
  }

  const formatTimestamp = (iso: string): string => {
    try {
      return new Date(iso).toLocaleTimeString();
    } catch {
      return iso;
    }
  };

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between">
        <h3 className="text-lg font-medium text-gray-900 dark:text-gray-100">Live Feed</h3>
        <div className="flex items-center gap-2">
          {pollError && (
            <span className="text-xs text-red-500 dark:text-red-400" role="alert">
              {pollError}
            </span>
          )}
          <span className="inline-flex items-center gap-1 text-xs text-gray-500 dark:text-gray-400">
            <span
              className={`h-2 w-2 rounded-full ${isActive ? 'animate-pulse bg-green-500' : 'bg-gray-400'}`}
            />
            {isActive ? 'Polling' : 'Paused'}
          </span>
        </div>
      </div>

      <div className="max-h-[500px] overflow-y-auto rounded-lg border border-gray-200 dark:border-gray-700">
        {notifications.length === 0 ? (
          <div className="p-8 text-center text-sm text-gray-500 dark:text-gray-400">
            No notifications in the last 60 minutes. Submit a notification to see it appear here.
          </div>
        ) : (
          <ul className="divide-y divide-gray-200 dark:divide-gray-700">
            {notifications.map((notification) => (
              <li
                key={notification.id}
                className={`px-4 py-3 transition-colors duration-300 ${
                  highlightedIds.has(notification.id)
                    ? 'bg-yellow-50 dark:bg-yellow-900/20'
                    : 'bg-white dark:bg-gray-900'
                }`}
              >
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-3">
                    <Badge variant={getStatusBadgeVariant(notification.status)}>
                      {notification.status}
                    </Badge>
                    <span className="font-mono text-xs text-gray-600 dark:text-gray-400">
                      {notification.id}
                    </span>
                  </div>
                  <div className="flex items-center gap-2">
                    <Badge variant="neutral">{notification.priority}</Badge>
                    <span className="text-xs text-gray-500 dark:text-gray-400">
                      {formatTimestamp(notification.createdAt)}
                    </span>
                  </div>
                </div>
              </li>
            ))}
          </ul>
        )}
      </div>
    </div>
  );
}
