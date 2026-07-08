import { useState, useEffect, useCallback } from 'react';
import { getAuditLogs } from '@/api/auditApi';
import { listApplications } from '@/api/applicationApi';
import type { AuditLog, AuditLogFilter, Application } from '@/api/types';
import {
  Table,
  TableHeader,
  TableBody,
  TableRow,
  TableHead,
  TableCell,
} from '@/components/ui/Table';
import { Select } from '@/components/ui/Select';
import { DateRangePicker } from '@/components/ui/DateRangePicker';
import { Pagination } from '@/components/ui/Pagination';
import { EmptyState } from '@/components/ui/EmptyState';
import { ErrorState } from '@/components/ui/ErrorState';
import { useToast } from '@/components/toast/useToast';
import { formatDateTime } from '@/utils/formatDate';
import { ChevronDown, ChevronRight } from 'lucide-react';

const OPERATION_TYPES = [
  { value: 'APPLICATION_REGISTERED', label: 'Application Registered' },
  { value: 'APPLICATION_ENABLED', label: 'Application Enabled' },
  { value: 'APPLICATION_DISABLED', label: 'Application Disabled' },
  { value: 'KEY_ROTATED', label: 'Key Rotated' },
  { value: 'CONFIG_UPDATED', label: 'Config Updated' },
  { value: 'ADMIN_REGISTERED', label: 'Admin Registered' },
  { value: 'TEMPLATE_CREATED', label: 'Template Created' },
  { value: 'TEMPLATE_UPDATED', label: 'Template Updated' },
  { value: 'TEMPLATE_DELETED', label: 'Template Deleted' },
];

export default function AuditLogsPage() {
  const { showToast } = useToast();

  // Applications for filter dropdown
  const [applications, setApplications] = useState<Application[]>([]);

  // Filter state
  const [applicationId, setApplicationId] = useState('');
  const [operationType, setOperationType] = useState('');
  const [from, setFrom] = useState<string | undefined>(undefined);
  const [to, setTo] = useState<string | undefined>(undefined);

  // Pagination state
  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(50);
  const [totalPages, setTotalPages] = useState(0);

  // Data state
  const [logs, setLogs] = useState<AuditLog[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Expanded rows for change summary
  const [expandedRows, setExpandedRows] = useState<Set<string>>(new Set());

  // Fetch applications for filter dropdown
  useEffect(() => {
    listApplications()
      .then(setApplications)
      .catch(() => {
        // Non-critical - filter dropdown just won't have apps
      });
  }, []);

  // Fetch audit logs
  const fetchLogs = useCallback(async () => {
    setLoading(true);
    setError(null);

    const filters: AuditLogFilter = {
      page,
      size: pageSize,
    };
    if (applicationId) filters.applicationId = applicationId;
    if (operationType) filters.operationType = operationType;
    // Convert local dates to ISO instants using browser timezone offset
    if (from) {
      const fromDate = new Date(`${from}T00:00:00`);
      filters.from = fromDate.toISOString();
    }
    if (to) {
      const toDate = new Date(`${to}T23:59:59`);
      filters.to = toDate.toISOString();
    }

    try {
      const response = await getAuditLogs(filters);
      setLogs(response.content);
      setTotalPages(response.totalPages);
    } catch (err) {
      const message = err instanceof Error ? err.message : 'Failed to load audit logs';
      setError(message);
      showToast({ type: 'error', message });
    } finally {
      setLoading(false);
    }
  }, [page, pageSize, applicationId, operationType, from, to, showToast]);

  useEffect(() => {
    fetchLogs();
  }, [fetchLogs]);

  // Reset page to 0 when filters change
  const handleApplicationChange = (e: React.ChangeEvent<HTMLSelectElement>) => {
    setApplicationId(e.target.value);
    setPage(0);
  };

  const handleOperationTypeChange = (e: React.ChangeEvent<HTMLSelectElement>) => {
    setOperationType(e.target.value);
    setPage(0);
  };

  const handleFromChange = (value: string) => {
    setFrom(value || undefined);
    setPage(0);
  };

  const handleToChange = (value: string) => {
    setTo(value || undefined);
    setPage(0);
  };

  const handleClearDates = () => {
    setFrom(undefined);
    setTo(undefined);
    setPage(0);
  };

  const handlePageChange = (newPage: number) => {
    setPage(newPage);
  };

  const handlePageSizeChange = (newSize: number) => {
    setPageSize(newSize);
    setPage(0);
  };

  const toggleRow = (id: string) => {
    setExpandedRows((prev) => {
      const next = new Set(prev);
      if (next.has(id)) {
        next.delete(id);
      } else {
        next.add(id);
      }
      return next;
    });
  };

  const applicationOptions = applications.map((app) => ({
    value: app.id,
    label: app.name,
  }));

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-gray-900 dark:text-gray-100">Audit Logs</h1>

      {/* Filter bar */}
      <div className="flex flex-wrap items-end gap-4">
        <div className="w-48">
          <Select
            id="filter-application"
            label="Application"
            options={applicationOptions}
            value={applicationId}
            onChange={handleApplicationChange}
            placeholder="All applications"
          />
        </div>
        <div className="w-48">
          <Select
            id="filter-operation"
            label="Operation Type"
            options={OPERATION_TYPES}
            value={operationType}
            onChange={handleOperationTypeChange}
            placeholder="All operations"
          />
        </div>
        <DateRangePicker
          from={from}
          to={to}
          onFromChange={handleFromChange}
          onToChange={handleToChange}
          onClear={handleClearDates}
        />
      </div>

      {/* Error state - preserve filters */}
      {error && !loading && (
        <ErrorState message={error} onRetry={fetchLogs} />
      )}

      {/* Empty state */}
      {!error && !loading && logs.length === 0 && (
        <EmptyState message="No audit logs match filters" />
      )}

      {/* Table */}
      {(loading || (!error && logs.length > 0)) && (
        <>
          <Table loading={loading}>
            <TableHeader>
              <TableRow>
                <TableHead />
                <TableHead>Timestamp</TableHead>
                <TableHead>Actor</TableHead>
                <TableHead>Operation Type</TableHead>
                <TableHead>Application</TableHead>
                <TableHead>Resource Type</TableHead>
                <TableHead>Resource ID</TableHead>
                <TableHead>Change Summary</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {logs.map((log) => {
                const isExpanded = expandedRows.has(log.id);
                const hasSummary =
                  log.changeSummary && Object.keys(log.changeSummary).length > 0;

                return (
                  <TableRow key={log.id}>
                    <TableCell className="w-8">
                      {hasSummary && (
                        <button
                          type="button"
                          onClick={() => toggleRow(log.id)}
                          aria-label={isExpanded ? 'Collapse details' : 'Expand details'}
                          className="p-0.5 text-gray-500 hover:text-gray-700 dark:text-gray-400 dark:hover:text-gray-200"
                        >
                          {isExpanded ? (
                            <ChevronDown className="h-4 w-4" />
                          ) : (
                            <ChevronRight className="h-4 w-4" />
                          )}
                        </button>
                      )}
                    </TableCell>
                    <TableCell className="whitespace-nowrap">
                      {formatDateTime(log.createdAt)}
                    </TableCell>
                    <TableCell>
                      <span className="text-sm">
                        {log.actorId}
                        <span className="ml-1 text-xs text-gray-500 dark:text-gray-400">
                          ({log.actorType})
                        </span>
                      </span>
                    </TableCell>
                    <TableCell>{log.operationType}</TableCell>
                    <TableCell>{log.applicationId ?? '—'}</TableCell>
                    <TableCell>{log.resourceType}</TableCell>
                    <TableCell className="font-mono text-xs">
                      {log.resourceId}
                    </TableCell>
                    <TableCell>
                      {hasSummary ? (
                        isExpanded ? (
                          <pre className="max-w-xs overflow-auto rounded bg-gray-100 p-2 text-xs dark:bg-gray-800">
                            {JSON.stringify(log.changeSummary, null, 2)}
                          </pre>
                        ) : (
                          <span className="text-xs text-gray-500 dark:text-gray-400 truncate block max-w-[200px]">
                            {JSON.stringify(log.changeSummary)}
                          </span>
                        )
                      ) : (
                        <span className="text-gray-500 dark:text-gray-500">—</span>
                      )}
                    </TableCell>
                  </TableRow>
                );
              })}
            </TableBody>
          </Table>

          {/* Pagination */}
          <Pagination
            page={page}
            totalPages={totalPages}
            pageSize={pageSize}
            onPageChange={handlePageChange}
            onPageSizeChange={handlePageSizeChange}
          />
        </>
      )}
    </div>
  );
}
