import { useState, useEffect, useCallback } from 'react';
import { useParams } from 'react-router-dom';
import { getApplication, updateConfig } from '@/api/applicationApi';
import { getAppMetrics } from '@/api/metricsApi';
import { getAuditLogs } from '@/api/auditApi';
import type { Application, AppMetrics, AuditLog, AppConfigRequest } from '@/api/types';
import { Card } from '@/components/ui/Card';
import { Input } from '@/components/ui/Input';
import { Button } from '@/components/ui/Button';
import { Badge } from '@/components/ui/Badge';
import { Skeleton } from '@/components/ui/Skeleton';
import { ErrorState } from '@/components/ui/ErrorState';
import {
  Table,
  TableHeader,
  TableBody,
  TableRow,
  TableHead,
  TableCell,
} from '@/components/ui/Table';
import { Pagination } from '@/components/ui/Pagination';
import { useToast } from '@/components/toast/useToast';
import { formatDateTime } from '@/utils/formatDate';

type TabName = 'overview' | 'configuration' | 'audit';

interface ConfigForm {
  preferredProvider: string;
  maxRetryAttempts: string;
  retryBaseDelaySecs: string;
  retryBackoffMultiplier: string;
  rateLimitPerHour: string;
  recipientRateLimitPerHour: string;
}

interface ConfigErrors {
  preferredProvider?: string;
  maxRetryAttempts?: string;
  retryBaseDelaySecs?: string;
  retryBackoffMultiplier?: string;
  rateLimitPerHour?: string;
  recipientRateLimitPerHour?: string;
}

function getStatusBadgeVariant(status: Application['status']) {
  switch (status) {
    case 'ACTIVE':
      return 'success';
    case 'DISABLED':
      return 'neutral';
    case 'DELETED':
      return 'danger';
    default:
      return 'neutral';
  }
}

export default function ApplicationDetailPage() {
  const { id } = useParams<{ id: string }>();
  const { showToast } = useToast();

  const [activeTab, setActiveTab] = useState<TabName>('overview');
  const [app, setApp] = useState<Application | null>(null);
  const [metrics, setMetrics] = useState<AppMetrics | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Config form state
  const [configForm, setConfigForm] = useState<ConfigForm>({
    preferredProvider: '',
    maxRetryAttempts: '',
    retryBaseDelaySecs: '',
    retryBackoffMultiplier: '',
    rateLimitPerHour: '',
    recipientRateLimitPerHour: '',
  });
  const [configErrors, setConfigErrors] = useState<ConfigErrors>({});
  const [configSaving, setConfigSaving] = useState(false);

  // Audit state
  const [auditLogs, setAuditLogs] = useState<AuditLog[]>([]);
  const [auditLoading, setAuditLoading] = useState(false);
  const [auditPage, setAuditPage] = useState(0);
  const [auditPageSize, setAuditPageSize] = useState(25);
  const [auditTotalPages, setAuditTotalPages] = useState(0);

  const fetchAppData = useCallback(async () => {
    if (!id) return;
    setLoading(true);
    setError(null);
    try {
      const [appData, metricsData] = await Promise.all([
        getApplication(id),
        getAppMetrics(id),
      ]);
      setApp(appData);
      setMetrics(metricsData);
      setConfigForm({
        preferredProvider: appData.preferredProvider || '',
        maxRetryAttempts: String(appData.maxRetryAttempts),
        retryBaseDelaySecs: String(appData.retryBaseDelaySecs),
        retryBackoffMultiplier: String(appData.retryBackoffMultiplier),
        rateLimitPerHour: String(appData.rateLimitPerHour),
        recipientRateLimitPerHour: String(appData.recipientRateLimitPerHour),
      });
    } catch {
      setError('Failed to load application details');
    } finally {
      setLoading(false);
    }
  }, [id]);

  const fetchAuditLogs = useCallback(async () => {
    if (!id) return;
    setAuditLoading(true);
    try {
      const response = await getAuditLogs({
        applicationId: id,
        page: auditPage,
        size: auditPageSize,
      });
      setAuditLogs(response.content);
      setAuditTotalPages(response.totalPages);
    } catch {
      showToast({ type: 'error', message: 'Failed to load audit logs' });
    } finally {
      setAuditLoading(false);
    }
  }, [id, auditPage, auditPageSize, showToast]);

  useEffect(() => {
    fetchAppData();
  }, [fetchAppData]);

  useEffect(() => {
    if (activeTab === 'audit') {
      fetchAuditLogs();
    }
  }, [activeTab, fetchAuditLogs]);

  function validateConfig(): boolean {
    const errors: ConfigErrors = {};
    const maxRetry = Number(configForm.maxRetryAttempts);
    const baseDelay = Number(configForm.retryBaseDelaySecs);
    const backoff = Number(configForm.retryBackoffMultiplier);
    const rateLimit = Number(configForm.rateLimitPerHour);
    const recipientLimit = Number(configForm.recipientRateLimitPerHour);

    if (isNaN(maxRetry) || maxRetry < 1 || maxRetry > 10) {
      errors.maxRetryAttempts = 'Must be between 1 and 10';
    }
    if (isNaN(baseDelay) || baseDelay < 1 || baseDelay > 3600) {
      errors.retryBaseDelaySecs = 'Must be between 1 and 3600';
    }
    if (isNaN(backoff) || backoff < 1 || backoff > 10) {
      errors.retryBackoffMultiplier = 'Must be between 1 and 10';
    }
    if (isNaN(rateLimit) || rateLimit < 1) {
      errors.rateLimitPerHour = 'Must be at least 1';
    }
    if (isNaN(recipientLimit) || recipientLimit < 1) {
      errors.recipientRateLimitPerHour = 'Must be at least 1';
    }

    setConfigErrors(errors);
    return Object.keys(errors).length === 0;
  }

  async function handleConfigSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!id || !validateConfig()) return;

    setConfigSaving(true);
    try {
      const config: AppConfigRequest = {
        preferredProvider: configForm.preferredProvider || undefined,
        maxRetryAttempts: Number(configForm.maxRetryAttempts),
        retryBaseDelaySecs: Number(configForm.retryBaseDelaySecs),
        retryBackoffMultiplier: Number(configForm.retryBackoffMultiplier),
        rateLimitPerHour: Number(configForm.rateLimitPerHour),
        recipientRateLimitPerHour: Number(configForm.recipientRateLimitPerHour),
      };
      const updatedApp = await updateConfig(id, config);
      setApp(updatedApp);
      showToast({ type: 'success', message: 'Configuration updated successfully' });
    } catch {
      showToast({ type: 'error', message: 'Failed to update configuration' });
    } finally {
      setConfigSaving(false);
    }
  }

  if (loading) {
    return (
      <div className="space-y-6">
        <Skeleton className="h-8 w-64" />
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-5">
          {Array.from({ length: 5 }, (_, i) => (
            <Skeleton key={i} className="h-24 w-full rounded-lg" />
          ))}
        </div>
      </div>
    );
  }

  if (error || !app) {
    return <ErrorState message={error || 'Application not found'} onRetry={fetchAppData} />;
  }

  const tabs: { key: TabName; label: string }[] = [
    { key: 'overview', label: 'Overview' },
    { key: 'configuration', label: 'Configuration' },
    { key: 'audit', label: 'Audit Logs' },
  ];

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex items-center gap-3">
        <h1 className="text-2xl font-bold text-gray-900 dark:text-gray-100">
          {app.name}
        </h1>
        <Badge variant={getStatusBadgeVariant(app.status)}>{app.status}</Badge>
      </div>

      {/* Tab Navigation */}
      <div className="border-b border-gray-200 dark:border-gray-700">
        <nav className="-mb-px flex space-x-8" aria-label="Tabs">
          {tabs.map((tab) => (
            <button
              key={tab.key}
              onClick={() => setActiveTab(tab.key)}
              className={`whitespace-nowrap border-b-2 px-1 py-3 text-sm font-medium transition-colors ${
                activeTab === tab.key
                  ? 'border-blue-500 text-blue-600 dark:border-blue-400 dark:text-blue-400'
                  : 'border-transparent text-gray-500 hover:border-gray-300 hover:text-gray-700 dark:text-gray-400 dark:hover:border-gray-600 dark:hover:text-gray-300'
              }`}
            >
              {tab.label}
            </button>
          ))}
        </nav>
      </div>

      {/* Tab Content */}
      {activeTab === 'overview' && (
        <OverviewTab metrics={metrics} />
      )}
      {activeTab === 'configuration' && (
        <ConfigurationTab
          form={configForm}
          errors={configErrors}
          saving={configSaving}
          onChange={(field, value) =>
            setConfigForm((prev) => ({ ...prev, [field]: value }))
          }
          onSubmit={handleConfigSubmit}
        />
      )}
      {activeTab === 'audit' && (
        <AuditTab
          logs={auditLogs}
          loading={auditLoading}
          page={auditPage}
          pageSize={auditPageSize}
          totalPages={auditTotalPages}
          onPageChange={setAuditPage}
          onPageSizeChange={(size) => {
            setAuditPageSize(size);
            setAuditPage(0);
          }}
        />
      )}
    </div>
  );
}

/* ─── Overview Tab ─────────────────────────────────────────────── */

function OverviewTab({ metrics }: { metrics: AppMetrics | null }) {
  if (!metrics) {
    return <Skeleton className="h-24 w-full" rows={3} />;
  }

  const cards = [
    { label: 'Total Notifications', value: metrics.totalNotifications, color: 'text-blue-600 dark:text-blue-400' },
    { label: 'Delivered', value: metrics.deliveredCount, color: 'text-green-600 dark:text-green-400' },
    { label: 'Failed', value: metrics.failedCount, color: 'text-red-600 dark:text-red-400' },
    { label: 'Retrying', value: metrics.retryingCount, color: 'text-amber-600 dark:text-amber-400' },
    { label: 'Queued', value: metrics.queuedCount, color: 'text-purple-600 dark:text-purple-400' },
  ];

  return (
    <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-5">
      {cards.map((card) => (
        <Card key={card.label}>
          <p className="text-sm font-medium text-gray-500 dark:text-gray-400">
            {card.label}
          </p>
          <p className={`mt-2 text-2xl font-bold ${card.color}`}>
            {card.value.toLocaleString()}
          </p>
        </Card>
      ))}
    </div>
  );
}

/* ─── Configuration Tab ────────────────────────────────────────── */

interface ConfigurationTabProps {
  form: ConfigForm;
  errors: ConfigErrors;
  saving: boolean;
  onChange: (field: keyof ConfigForm, value: string) => void;
  onSubmit: (e: React.FormEvent) => void;
}

function ConfigurationTab({ form, errors, saving, onChange, onSubmit }: ConfigurationTabProps) {
  return (
    <Card>
      <form onSubmit={onSubmit} className="space-y-6">
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Input
            id="preferredProvider"
            label="Preferred Provider"
            value={form.preferredProvider}
            onChange={(e) => onChange('preferredProvider', e.target.value)}
            error={errors.preferredProvider}
            placeholder="e.g., ses, sendgrid"
          />
          <Input
            id="maxRetryAttempts"
            label="Max Retry Attempts"
            type="number"
            min={1}
            max={10}
            value={form.maxRetryAttempts}
            onChange={(e) => onChange('maxRetryAttempts', e.target.value)}
            error={errors.maxRetryAttempts}
          />
          <Input
            id="retryBaseDelaySecs"
            label="Retry Base Delay (seconds)"
            type="number"
            min={1}
            max={3600}
            value={form.retryBaseDelaySecs}
            onChange={(e) => onChange('retryBaseDelaySecs', e.target.value)}
            error={errors.retryBaseDelaySecs}
          />
          <Input
            id="retryBackoffMultiplier"
            label="Retry Backoff Multiplier"
            type="number"
            min={1}
            max={10}
            value={form.retryBackoffMultiplier}
            onChange={(e) => onChange('retryBackoffMultiplier', e.target.value)}
            error={errors.retryBackoffMultiplier}
          />
          <Input
            id="rateLimitPerHour"
            label="Rate Limit Per Hour"
            type="number"
            min={1}
            value={form.rateLimitPerHour}
            onChange={(e) => onChange('rateLimitPerHour', e.target.value)}
            error={errors.rateLimitPerHour}
          />
          <Input
            id="recipientRateLimitPerHour"
            label="Recipient Rate Limit Per Hour"
            type="number"
            min={1}
            value={form.recipientRateLimitPerHour}
            onChange={(e) => onChange('recipientRateLimitPerHour', e.target.value)}
            error={errors.recipientRateLimitPerHour}
          />
        </div>
        <div className="flex justify-end">
          <Button type="submit" loading={saving}>
            Save Configuration
          </Button>
        </div>
      </form>
    </Card>
  );
}

/* ─── Audit Tab ────────────────────────────────────────────────── */

interface AuditTabProps {
  logs: AuditLog[];
  loading: boolean;
  page: number;
  pageSize: number;
  totalPages: number;
  onPageChange: (page: number) => void;
  onPageSizeChange: (size: number) => void;
}

function AuditTab({ logs, loading, page, pageSize, totalPages, onPageChange, onPageSizeChange }: AuditTabProps) {
  return (
    <div className="space-y-4">
      <Table loading={loading}>
        <TableHeader>
          <TableRow>
            <TableHead>Timestamp</TableHead>
            <TableHead>Actor</TableHead>
            <TableHead>Operation</TableHead>
            <TableHead>Resource Type</TableHead>
            <TableHead>Resource ID</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {logs.length === 0 && !loading ? (
            <TableRow>
              <TableCell colSpan={5} className="text-center py-8 text-gray-500 dark:text-gray-400">
                No audit logs found
              </TableCell>
            </TableRow>
          ) : (
            logs.map((log) => (
              <TableRow key={log.id}>
                <TableCell>{formatDateTime(log.createdAt)}</TableCell>
                <TableCell>{log.actorId}</TableCell>
                <TableCell>{log.operationType}</TableCell>
                <TableCell>{log.resourceType}</TableCell>
                <TableCell className="font-mono text-xs">{log.resourceId}</TableCell>
              </TableRow>
            ))
          )}
        </TableBody>
      </Table>
      <Pagination
        page={page}
        totalPages={totalPages}
        pageSize={pageSize}
        onPageChange={onPageChange}
        onPageSizeChange={onPageSizeChange}
      />
    </div>
  );
}
