import { useState } from 'react';
import { useNavigate, useSearchParams, Link } from 'react-router-dom';
import { ArrowLeft } from 'lucide-react';
import { createTemplate } from '@/api/templateApi';
import { useToast } from '@/components/toast/useToast';
import { StarterTemplatePicker } from '@/components/templates/StarterTemplatePicker';
import { TemplateForm, type TemplateFormValues } from '@/components/templates/TemplateForm';
import type { ParsedError } from '@/api/client';

type PageState =
  | { step: 'pick' }
  | { step: 'form'; initialValues: TemplateFormValues };

export default function TemplateCreatePage() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const { showToast } = useToast();

  const appId = searchParams.get('appId') || '';

  const [pageState, setPageState] = useState<PageState>({ step: 'pick' });
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [serverError, setServerError] = useState<string | null>(null);

  const handleSelectStarter = (data: { subject: string; body: string }) => {
    setPageState({
      step: 'form',
      initialValues: { name: '', subject: data.subject, body: data.body },
    });
  };

  const handleSelectBlank = () => {
    setPageState({
      step: 'form',
      initialValues: { name: '', subject: '', body: '' },
    });
  };

  const handleSubmit = async (values: TemplateFormValues) => {
    setIsSubmitting(true);
    setServerError(null);

    try {
      await createTemplate({
        applicationId: appId,
        name: values.name,
        subject: values.subject,
        body: values.body,
      });
      navigate(`/templates?appId=${appId}`);
    } catch (err: unknown) {
      const parsed = err as ParsedError;
      if (parsed.code === 'VALIDATION_ERROR' || parsed.code === 'DUPLICATE_NAME') {
        setServerError(parsed.message);
      } else if (parsed.code === 'NETWORK_ERROR') {
        showToast({ type: 'error', message: parsed.message });
      } else {
        showToast({ type: 'error', message: parsed.message || 'Failed to create template' });
      }
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center gap-4">
        <Link
          to={`/templates?appId=${appId}`}
          className="inline-flex items-center gap-1 text-sm text-gray-500 hover:text-gray-700 dark:text-gray-400 dark:hover:text-gray-200"
        >
          <ArrowLeft className="h-4 w-4" aria-hidden="true" />
          Back to Templates
        </Link>
      </div>

      <h1 className="text-2xl font-bold text-gray-900 dark:text-gray-100">
        Create Template
      </h1>

      {pageState.step === 'pick' && (
        <StarterTemplatePicker
          onSelect={handleSelectStarter}
          onSelectBlank={handleSelectBlank}
        />
      )}

      {pageState.step === 'form' && (
        <TemplateForm
          initialValues={pageState.initialValues}
          onSubmit={handleSubmit}
          isSubmitting={isSubmitting}
          serverError={serverError}
        />
      )}
    </div>
  );
}
