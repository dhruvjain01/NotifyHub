import { useState, useEffect, useCallback } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { Plus } from 'lucide-react';
import { listTemplates, deleteTemplate } from '@/api/templateApi';
import type { TemplateResponse } from '@/api/types';
import { ApplicationSelector } from '@/components/templates/ApplicationSelector';
import { TemplateTable } from '@/components/templates/TemplateTable';
import { TemplatePreviewModal } from '@/components/templates/TemplatePreviewModal';
import { Button } from '@/components/ui/Button';
import { ConfirmDialog } from '@/components/ui/ConfirmDialog';
import { ErrorState } from '@/components/ui/ErrorState';
import { EmptyState } from '@/components/ui/EmptyState';
import { useToast } from '@/components/toast/useToast';

export default function TemplatesPage() {
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();
  const { showToast } = useToast();

  // Read appId from URL so it persists across navigations
  const initialAppId = searchParams.get('appId');
  const [selectedAppId, setSelectedAppId] = useState<string | null>(initialAppId);
  const [templates, setTemplates] = useState<TemplateResponse[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  // Preview modal state
  const [previewTemplate, setPreviewTemplate] = useState<TemplateResponse | null>(null);

  // Delete confirmation state
  const [templateToDelete, setTemplateToDelete] = useState<TemplateResponse | null>(null);
  const [deleteLoading, setDeleteLoading] = useState(false);

  const fetchTemplates = useCallback(async (appId: string) => {
    setLoading(true);
    setError(null);
    try {
      const data = await listTemplates(appId);
      setTemplates(data);
    } catch {
      setError('Failed to load templates');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    if (selectedAppId) {
      fetchTemplates(selectedAppId);
    }
  }, [selectedAppId, fetchTemplates]);

  const handleAppChange = (appId: string) => {
    setSelectedAppId(appId);
    setTemplates([]);
    // Persist in URL
    setSearchParams({ appId });
  };

  const handleEdit = (template: TemplateResponse) => {
    navigate(`/templates/${template.id}/edit?appId=${selectedAppId}`);
  };

  const handlePreview = (template: TemplateResponse) => {
    setPreviewTemplate(template);
  };

  const handleDeleteClick = (template: TemplateResponse) => {
    setTemplateToDelete(template);
  };

  const handleDeleteConfirm = async () => {
    if (!templateToDelete) return;

    setDeleteLoading(true);
    try {
      await deleteTemplate(templateToDelete.id);
      setTemplates((prev) => prev.filter((t) => t.id !== templateToDelete.id));
      setTemplateToDelete(null);
    } catch {
      setTemplateToDelete(null);
      showToast({ type: 'error', message: 'Failed to delete template. Please try again.' });
    } finally {
      setDeleteLoading(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-bold text-gray-900 dark:text-gray-100">
          Templates
        </h1>
        {selectedAppId && (
          <Button onClick={() => navigate(`/templates/create?appId=${selectedAppId}`)}>
            <Plus className="mr-2 h-4 w-4" aria-hidden="true" />
            Create Template
          </Button>
        )}
      </div>

      <div className="max-w-sm">
        <ApplicationSelector value={selectedAppId} onChange={handleAppChange} />
      </div>

      {!selectedAppId && (
        <p className="text-sm text-gray-500 dark:text-gray-400">
          Select an application to view its templates.
        </p>
      )}

      {selectedAppId && error && (
        <ErrorState message={error} onRetry={() => fetchTemplates(selectedAppId)} />
      )}

      {selectedAppId && !error && loading && (
        <TemplateTable
          templates={[]}
          onEdit={handleEdit}
          onPreview={handlePreview}
          onDelete={handleDeleteClick}
          loading
        />
      )}

      {selectedAppId && !error && !loading && templates.length === 0 && (
        <EmptyState
          message="No templates found for this application."
          actionLabel="Create Template"
          onAction={() => navigate(`/templates/create?appId=${selectedAppId}`)}
        />
      )}

      {selectedAppId && !error && !loading && templates.length > 0 && (
        <TemplateTable
          templates={templates}
          onEdit={handleEdit}
          onPreview={handlePreview}
          onDelete={handleDeleteClick}
        />
      )}

      {/* Preview Modal */}
      {previewTemplate && (
        <TemplatePreviewModal
          templateId={previewTemplate.id}
          subject={previewTemplate.subject}
          body={previewTemplate.body}
          open={previewTemplate !== null}
          onClose={() => setPreviewTemplate(null)}
        />
      )}

      {/* Delete Confirmation Dialog */}
      <ConfirmDialog
        isOpen={templateToDelete !== null}
        onClose={() => setTemplateToDelete(null)}
        title="Delete Template"
        message={`Are you sure you want to delete "${templateToDelete?.name ?? ''}"? This action cannot be undone from the UI.`}
        confirmLabel="Delete"
        variant="danger"
        onConfirm={handleDeleteConfirm}
        loading={deleteLoading}
      />
    </div>
  );
}
