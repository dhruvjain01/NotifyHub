import { useState, useEffect, useCallback } from 'react';
import { useParams, useNavigate, useSearchParams, Link } from 'react-router-dom';
import { getTemplate, updateTemplate } from '@/api/templateApi';
import type { TemplateResponse } from '@/api/types';
import { TemplateForm, type TemplateFormValues } from '@/components/templates/TemplateForm';
import { VersionHistoryPanel } from '@/components/templates/VersionHistoryPanel';
import { Skeleton } from '@/components/ui/Skeleton';
import { ArrowLeft } from 'lucide-react';

export default function TemplateEditPage() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const appId = searchParams.get('appId') || '';

  const [template, setTemplate] = useState<TemplateResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [fetchError, setFetchError] = useState<string | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [serverError, setServerError] = useState<string | null>(null);

  const fetchTemplate = useCallback(async () => {
    if (!id) return;
    setLoading(true);
    setFetchError(null);
    try {
      const data = await getTemplate(id);
      setTemplate(data);
    } catch {
      setFetchError('Failed to load template');
    } finally {
      setLoading(false);
    }
  }, [id]);

  useEffect(() => {
    fetchTemplate();
  }, [fetchTemplate]);

  const handleSubmit = async (values: TemplateFormValues) => {
    if (!id) return;
    setIsSubmitting(true);
    setServerError(null);
    try {
      await updateTemplate(id, { subject: values.subject, body: values.body });
      navigate(`/templates?appId=${appId}`);
    } catch (err: unknown) {
      const message =
        err instanceof Error ? err.message : 'Failed to update template';
      if (
        typeof err === 'object' &&
        err !== null &&
        'response' in err &&
        typeof (err as { response?: { data?: { message?: string } } }).response?.data?.message === 'string'
      ) {
        setServerError((err as { response: { data: { message: string } } }).response.data.message);
      } else {
        setServerError(message);
      }
    } finally {
      setIsSubmitting(false);
    }
  };

  if (loading) {
    return (
      <div className="space-y-6">
        <Skeleton className="h-8 w-48" />
        <div className="space-y-4">
          <Skeleton className="h-10 w-full" />
          <Skeleton className="h-10 w-full" />
          <Skeleton className="h-64 w-full" />
        </div>
      </div>
    );
  }

  if (fetchError || !template) {
    return (
      <div className="space-y-4">
        <div className="rounded-md border border-red-200 bg-red-50 p-4 text-sm text-red-700 dark:border-red-800 dark:bg-red-900/20 dark:text-red-400" role="alert">
          {fetchError || 'Template not found'}
        </div>
        <Link
          to={`/templates?appId=${appId}`}
          className="inline-flex items-center gap-1 text-sm text-blue-600 hover:text-blue-800 dark:text-blue-400 dark:hover:text-blue-300"
        >
          <ArrowLeft className="h-4 w-4" />
          Back to Templates
        </Link>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center gap-3">
        <Link
          to={`/templates?appId=${appId}`}
          className="text-gray-500 hover:text-gray-700 dark:text-gray-400 dark:hover:text-gray-200"
          aria-label="Back to templates"
        >
          <ArrowLeft className="h-5 w-5" />
        </Link>
        <h1 className="text-2xl font-bold text-gray-900 dark:text-gray-100">
          Edit Template
        </h1>
      </div>

      <TemplateForm
        initialValues={{
          name: template.name,
          subject: template.subject,
          body: template.body,
        }}
        onSubmit={handleSubmit}
        isSubmitting={isSubmitting}
        serverError={serverError}
        nameReadOnly={true}
      />

      <VersionHistoryPanel templateId={id!} />
    </div>
  );
}
