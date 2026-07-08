import { useState, useEffect } from 'react';
import { AppWindow, Send, CheckCircle, XCircle, Info } from 'lucide-react';
import { getDashboard } from '@/api/metricsApi';
import type { DashboardOverview } from '@/api/types';
import { Card } from '@/components/ui/Card';
import { Badge } from '@/components/ui/Badge';
import { Skeleton } from '@/components/ui/Skeleton';
import { ErrorState } from '@/components/ui/ErrorState';
import { EmptyState } from '@/components/ui/EmptyState';
import {
  Table,
  TableHeader,
  TableBody,
  TableRow,
  TableHead,
  TableCell,
} from '@/components/ui/Table';
import { formatDate } from '@/utils/formatDate';
import { useToast } from '@/components/toast/useToast';

export default function DashboardPage() {
  const [data, setData] = useState<DashboardOverview | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const { showToast } = useToast();

  async function fetchData() {
    setLoading(true);
    setError(null);
    try {
      const result = await getDashboard();
      setData(result);
    } catch (err: unknown) {
      const message =
        err instanceof Error ? err.message : 'Failed to load dashboard';
      setError(message);
      showToast({ type: 'error', message });
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    fetchData();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  if (loading) {
    return (
      <div className="space-y-6">
        <Skeleton className="h-8 w-48" />
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {Array.from({ length: 4 }, (_, i) => (
            <Skeleton key={i} className="h-28 rounded-lg" />
          ))}
        </div>
        <Skeleton className="h-48 rounded-lg" />
        <Skeleton className="h-48 rounded-lg" />
      </div>
    );
  }

  if (error) {
    return <ErrorState message={error} onRetry={fetchData} />;
  }

  if (!data) {
    return <ErrorState message="No data available" onRetry={fetchData} />;
  }

  const stats = [
    {
      label: 'Total Apps',
      value: data.overview.totalApplications,
      icon: AppWindow,
      color: 'text-blue-600 dark:text-blue-400',
      bg: 'bg-blue-50 dark:bg-blue-900/20',
      info: 'Number of registered applications sending notifications through NotifyHub.',
    },
    {
      label: 'Total Notifications',
      value: data.overview.totalNotifications,
      icon: Send,
      color: 'text-purple-600 dark:text-purple-400',
      bg: 'bg-purple-50 dark:bg-purple-900/20',
      info: 'Total notifications submitted across all applications (includes pending, delivered, and failed).',
    },
    {
      label: 'Delivered',
      value: data.overview.deliveredCount,
      icon: CheckCircle,
      color: 'text-green-600 dark:text-green-400',
      bg: 'bg-green-50 dark:bg-green-900/20',
      info: 'Notifications successfully delivered to the recipient via email provider.',
    },
    {
      label: 'Failed',
      value: data.overview.failedCount,
      icon: XCircle,
      color: 'text-red-600 dark:text-red-400',
      bg: 'bg-red-50 dark:bg-red-900/20',
      info: 'Notifications that failed permanently after exhausting all retry attempts.',
    },
  ];

  return (
    <div className="space-y-8">
      {/* Page Title */}
      <h1 className="text-2xl font-bold text-gray-900 dark:text-gray-100">
        Dashboard
      </h1>

      {/* Stats Grid */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        {stats.map((stat) => {
          const Icon = stat.icon;
          return (
            <Card key={stat.label} className="relative flex items-center gap-4">
              <div className={`rounded-lg p-3 ${stat.bg}`}>
                <Icon className={`h-6 w-6 ${stat.color}`} aria-hidden="true" />
              </div>
              <div>
                <p className="text-sm text-gray-500 dark:text-gray-400">
                  {stat.label}
                </p>
                <p className="text-2xl font-bold text-gray-900 dark:text-gray-100">
                  {stat.value.toLocaleString()}
                </p>
              </div>
              <div className="group absolute right-3 top-3">
                <Info
                  className="h-4 w-4 text-gray-400 cursor-help dark:text-gray-500"
                  aria-hidden="true"
                />
                <div
                  role="tooltip"
                  className="pointer-events-none absolute right-0 top-6 z-10 w-48 rounded-md bg-gray-900 px-3 py-2 text-xs text-white opacity-0 shadow-lg transition-opacity group-hover:opacity-100 dark:bg-gray-700"
                >
                  {stat.info}
                </div>
              </div>
            </Card>
          );
        })}
      </div>

      {/* Provider Health Section */}
      <section>
        <h2 className="mb-4 text-lg font-semibold text-gray-900 dark:text-gray-100">
          Provider Health
          <span className="ml-2 text-sm font-normal text-gray-500 dark:text-gray-400">
            Past 24 hrs
          </span>
        </h2>
        {data.providerHealth.length === 0 ? (
          <EmptyState message="No providers configured" />
        ) : (
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {data.providerHealth.map((provider) => (
              <Card key={provider.providerName}>
                <div className="flex items-center justify-between mb-3">
                  <h3 className="font-medium text-gray-900 dark:text-gray-100">
                    {provider.providerName}
                  </h3>
                  <Badge
                    variant={
                      provider.status === 'HEALTHY' ? 'success' : 'warning'
                    }
                  >
                    {provider.status}
                  </Badge>
                </div>
                <div className="space-y-2">
                  <div className="flex items-center justify-between text-sm">
                    <span className="text-gray-500 dark:text-gray-400">
                      Success Rate
                    </span>
                    <span className="font-medium text-gray-900 dark:text-gray-100">
                      {provider.totalCount > 0
                        ? `${(provider.successRate * 100).toFixed(1)}% (${provider.successCount}/${provider.totalCount})`
                        : 'No data yet'}
                    </span>
                  </div>
                  <div
                    className="h-2 w-full rounded-full bg-gray-200 dark:bg-gray-700"
                    role="progressbar"
                    aria-valuenow={provider.totalCount > 0 ? Math.round(provider.successRate * 100) : 0}
                    aria-valuemin={0}
                    aria-valuemax={100}
                    aria-label={`${provider.providerName} success rate`}
                  >
                    <div
                      className={`h-2 rounded-full ${
                        provider.totalCount === 0
                          ? 'bg-gray-300 dark:bg-gray-600'
                          : provider.status === 'HEALTHY'
                            ? 'bg-green-500'
                            : 'bg-amber-500'
                      }`}
                      style={{ width: provider.totalCount > 0 ? `${Math.min(provider.successRate * 100, 100)}%` : '0%' }}
                    />
                  </div>
                </div>
              </Card>
            ))}
          </div>
        )}
      </section>

      {/* Recent Applications Section */}
      <section>
        <h2 className="mb-4 text-lg font-semibold text-gray-900 dark:text-gray-100">
          Recent Applications
        </h2>
        {data.applications.length === 0 ? (
          <EmptyState message="No applications yet" />
        ) : (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Name</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Created</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {data.applications.map((app) => (
                <TableRow key={app.id}>
                  <TableCell className="font-medium">{app.name}</TableCell>
                  <TableCell>
                    <Badge
                      variant={
                        app.status === 'ACTIVE' ? 'success' : 'neutral'
                      }
                    >
                      {app.status}
                    </Badge>
                  </TableCell>
                  <TableCell>{formatDate(app.createdAt)}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        )}
      </section>
    </div>
  );
}
