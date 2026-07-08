import { useState, useEffect, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import { Power, RefreshCw, Eye, Plus } from 'lucide-react';
import {
  listApplications,
  enableApplication,
  disableApplication,
  rotateKey,
} from '@/api/applicationApi';
import type { Application, RegisterAppResponse } from '@/api/types';
import {
  Table,
  TableHeader,
  TableBody,
  TableRow,
  TableHead,
  TableCell,
} from '@/components/ui/Table';
import { Badge } from '@/components/ui/Badge';
import { Button } from '@/components/ui/Button';
import { ConfirmDialog } from '@/components/ui/ConfirmDialog';
import { Skeleton } from '@/components/ui/Skeleton';
import { ErrorState } from '@/components/ui/ErrorState';
import { EmptyState } from '@/components/ui/EmptyState';
import { useToast } from '@/components/toast/useToast';
import { formatDate } from '@/utils/formatDate';
import { RegisterAppModal } from './RegisterAppModal';
import { ApiKeyDialog } from './ApiKeyDialog';

type ConfirmActionType = 'enable' | 'disable' | 'rotateKey';

interface ConfirmAction {
  type: ConfirmActionType;
  app: Application;
}

export default function ApplicationsPage() {
  const navigate = useNavigate();
  const { showToast } = useToast();

  const [applications, setApplications] = useState<Application[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [showRegisterModal, setShowRegisterModal] = useState(false);
  const [confirmAction, setConfirmAction] = useState<ConfirmAction | null>(null);
  const [actionLoading, setActionLoading] = useState(false);
  const [rotatedKey, setRotatedKey] = useState<{ appId: string; key: string } | null>(null);
  const [newAppKey, setNewAppKey] = useState<{ appId: string; key: string } | null>(null);

  const fetchApplications = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await listApplications();
      const sorted = [...data].sort(
        (a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime()
      );
      setApplications(sorted);
    } catch {
      setError('Failed to load applications');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchApplications();
  }, [fetchApplications]);

  const handleRegisterSuccess = (response: RegisterAppResponse) => {
    setNewAppKey({ appId: response.id, key: response.apiKey });
    fetchApplications();
  };

  const handleConfirm = async () => {
    if (!confirmAction) return;

    setActionLoading(true);
    try {
      const { type, app } = confirmAction;

      if (type === 'enable') {
        const updated = await enableApplication(app.id);
        setApplications((prev) =>
          prev.map((a) => (a.id === app.id ? updated : a))
        );
        showToast({ type: 'success', message: `${app.name} enabled` });
      } else if (type === 'disable') {
        const updated = await disableApplication(app.id);
        setApplications((prev) =>
          prev.map((a) => (a.id === app.id ? updated : a))
        );
        showToast({ type: 'success', message: `${app.name} disabled` });
      } else if (type === 'rotateKey') {
        const result = await rotateKey(app.id);
        setRotatedKey({ appId: app.id, key: result.apiKey });
        showToast({ type: 'success', message: `New API key: ${result.apiKey}` });
      }
    } catch {
      showToast({ type: 'error', message: `Action failed. Please try again.` });
    } finally {
      setActionLoading(false);
      setConfirmAction(null);
    }
  };

  const getConfirmDialogProps = () => {
    if (!confirmAction) {
      return { title: '', message: '', confirmLabel: '', variant: 'danger' as const };
    }

    switch (confirmAction.type) {
      case 'enable':
        return {
          title: 'Enable Application',
          message: `Are you sure you want to enable "${confirmAction.app.name}"?`,
          confirmLabel: 'Enable',
          variant: 'primary' as const,
        };
      case 'disable':
        return {
          title: 'Disable Application',
          message: `Are you sure you want to disable "${confirmAction.app.name}"?`,
          confirmLabel: 'Disable',
          variant: 'danger' as const,
        };
      case 'rotateKey':
        return {
          title: 'Rotate API Key',
          message: `Are you sure you want to rotate the API key for "${confirmAction.app.name}"? The current key will be invalidated immediately.`,
          confirmLabel: 'Rotate Key',
          variant: 'danger' as const,
        };
    }
  };

  if (loading) {
    return (
      <div className="space-y-4">
        <div className="flex items-center justify-between">
          <Skeleton className="h-8 w-48" />
          <Skeleton className="h-10 w-44" />
        </div>
        <Skeleton rows={5} className="h-12" />
      </div>
    );
  }

  if (error) {
    return <ErrorState message={error} onRetry={fetchApplications} />;
  }

  const dialogProps = getConfirmDialogProps();

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-bold text-gray-900 dark:text-gray-100">
          Applications
        </h1>
        <Button onClick={() => setShowRegisterModal(true)}>
          <Plus className="mr-2 h-4 w-4" aria-hidden="true" />
          Register Application
        </Button>
      </div>

      {applications.length === 0 ? (
        <EmptyState
          message="No applications registered yet."
          actionLabel="Register Application"
          onAction={() => setShowRegisterModal(true)}
        />
      ) : (
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Name</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Provider</TableHead>
              <TableHead>Rate Limit/hr</TableHead>
              <TableHead>Created</TableHead>
              <TableHead>Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {applications.map((app) => (
              <TableRow key={app.id}>
                <TableCell className="font-medium">{app.name}</TableCell>
                <TableCell>
                  <Badge variant={app.status === 'ACTIVE' ? 'success' : 'neutral'}>
                    {app.status}
                  </Badge>
                </TableCell>
                <TableCell>{app.preferredProvider || '—'}</TableCell>
                <TableCell>{app.rateLimitPerHour}</TableCell>
                <TableCell>{formatDate(app.createdAt)}</TableCell>
                <TableCell>
                  <div className="flex items-center gap-2">
                    <Button
                      variant="ghost"
                      size="sm"
                      onClick={() =>
                        setConfirmAction({
                          type: app.status === 'ACTIVE' ? 'disable' : 'enable',
                          app,
                        })
                      }
                      title={app.status === 'ACTIVE' ? 'Disable' : 'Enable'}
                    >
                      <Power className="h-4 w-4" aria-hidden="true" />
                      <span className="sr-only">
                        {app.status === 'ACTIVE' ? 'Disable' : 'Enable'}
                      </span>
                    </Button>
                    <Button
                      variant="ghost"
                      size="sm"
                      onClick={() => setConfirmAction({ type: 'rotateKey', app })}
                      title="Rotate Key"
                    >
                      <RefreshCw className="h-4 w-4" aria-hidden="true" />
                      <span className="sr-only">Rotate Key</span>
                    </Button>
                    <Button
                      variant="ghost"
                      size="sm"
                      onClick={() => navigate(`/applications/${app.id}`)}
                      title="View Details"
                    >
                      <Eye className="h-4 w-4" aria-hidden="true" />
                      <span className="sr-only">View Details</span>
                    </Button>
                  </div>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      )}

      <ConfirmDialog
        isOpen={confirmAction !== null}
        onClose={() => setConfirmAction(null)}
        title={dialogProps.title}
        message={dialogProps.message}
        confirmLabel={dialogProps.confirmLabel}
        variant={dialogProps.variant}
        onConfirm={handleConfirm}
        loading={actionLoading}
      />

      {/* Register Application Modal */}
      <RegisterAppModal
        isOpen={showRegisterModal}
        onClose={() => setShowRegisterModal(false)}
        onSuccess={handleRegisterSuccess}
      />

      {/* API Key Dialog for newly registered apps */}
      <ApiKeyDialog
        isOpen={newAppKey !== null}
        onClose={() => setNewAppKey(null)}
        appId={newAppKey?.appId || ''}
        apiKey={newAppKey?.key || ''}
      />

      {/* API Key Dialog for rotated keys */}
      <ApiKeyDialog
        isOpen={rotatedKey !== null}
        onClose={() => setRotatedKey(null)}
        appId={rotatedKey?.appId || ''}
        apiKey={rotatedKey?.key || ''}
      />
    </div>
  );
}
