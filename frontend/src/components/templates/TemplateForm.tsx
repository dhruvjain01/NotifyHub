import { useState, useCallback, useRef, useEffect, type FormEvent } from 'react';
import { Input } from '@/components/ui/Input';
import { Button } from '@/components/ui/Button';
import { cn } from '@/utils/cn';

export interface TemplateFormValues {
  name: string;
  subject: string;
  body: string;
}

interface TemplateFormProps {
  initialValues: TemplateFormValues;
  onSubmit: (values: TemplateFormValues) => void;
  isSubmitting: boolean;
  serverError?: string | null;
  nameReadOnly?: boolean;
}

interface FieldErrors {
  name?: string;
  subject?: string;
  body?: string;
}

function validateField(field: 'name' | 'subject' | 'body', value: string): string | undefined {
  const trimmed = value.trim();

  switch (field) {
    case 'name':
      if (!trimmed) return 'Name is required';
      if (value.length > 128) return 'Name must be 128 characters or less';
      return undefined;
    case 'subject':
      if (!trimmed) return 'Subject is required';
      if (value.length > 256) return 'Subject must be 256 characters or less';
      return undefined;
    case 'body':
      if (!trimmed) return 'Body is required';
      if (value.length > 65536) return 'Body must be 65,536 characters or less';
      return undefined;
  }
}

export function validateTemplateField(field: 'name' | 'subject' | 'body', value: string): string | undefined {
  return validateField(field, value);
}

function LivePreviewIframe({ html }: { html: string }) {
  const iframeRef = useRef<HTMLIFrameElement>(null);

  useEffect(() => {
    const iframe = iframeRef.current;
    if (!iframe) return;

    // Use srcdoc for a cleaner approach that works with sandbox
    iframe.srcdoc = html;
  }, [html]);

  return (
    <iframe
      ref={iframeRef}
      sandbox="allow-same-origin"
      title="Live template preview"
      className="h-full w-full border-0"
    />
  );
}

export function TemplateForm({
  initialValues,
  onSubmit,
  isSubmitting,
  serverError,
  nameReadOnly = false,
}: TemplateFormProps) {
  const [values, setValues] = useState<TemplateFormValues>(initialValues);
  const [errors, setErrors] = useState<FieldErrors>({});
  const [touched, setTouched] = useState<Record<string, boolean>>({});

  const handleChange = useCallback((field: keyof TemplateFormValues, value: string) => {
    setValues((prev) => ({ ...prev, [field]: value }));
    setTouched((prev) => ({ ...prev, [field]: true }));
    const error = validateField(field, value);
    setErrors((prev) => ({ ...prev, [field]: error }));
  }, []);

  const handleBlur = useCallback((field: keyof TemplateFormValues) => {
    setTouched((prev) => ({ ...prev, [field]: true }));
    const error = validateField(field, values[field]);
    setErrors((prev) => ({ ...prev, [field]: error }));
  }, [values]);

  const isFormValid = useCallback(() => {
    const nameError = validateField('name', values.name);
    const subjectError = validateField('subject', values.subject);
    const bodyError = validateField('body', values.body);
    return !nameError && !subjectError && !bodyError;
  }, [values]);

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault();

    // Validate all fields on submit
    const nameError = validateField('name', values.name);
    const subjectError = validateField('subject', values.subject);
    const bodyError = validateField('body', values.body);

    setTouched({ name: true, subject: true, body: true });
    setErrors({ name: nameError, subject: subjectError, body: bodyError });

    if (nameError || subjectError || bodyError) {
      return;
    }

    onSubmit(values);
  };

  const submitDisabled = !isFormValid() || isSubmitting;

  return (
    <form onSubmit={handleSubmit} className="space-y-6">
      {serverError && (
        <div className="rounded-md border border-red-200 bg-red-50 p-3 text-sm text-red-700 dark:border-red-800 dark:bg-red-900/20 dark:text-red-400" role="alert">
          {serverError}
        </div>
      )}

      <Input
        id="template-name"
        label="Template Name"
        value={values.name}
        onChange={(e) => handleChange('name', e.target.value)}
        onBlur={() => handleBlur('name')}
        error={touched.name ? errors.name : undefined}
        placeholder="e.g., welcome-email"
        disabled={nameReadOnly}
        readOnly={nameReadOnly}
        maxLength={128}
      />

      <Input
        id="template-subject"
        label="Subject"
        value={values.subject}
        onChange={(e) => handleChange('subject', e.target.value)}
        onBlur={() => handleBlur('subject')}
        error={touched.subject ? errors.subject : undefined}
        placeholder="e.g., Welcome to {{appName}}, {{name}}!"
        maxLength={256}
      />

      <div className="w-full">
        <label
          htmlFor="template-body"
          className="mb-1 block text-sm font-medium text-gray-700 dark:text-gray-300"
        >
          Body (HTML)
        </label>
        <div className="grid grid-cols-1 gap-4 lg:grid-cols-2 items-start">
          {/* HTML Editor */}
          <div className="flex flex-col">
            <div className="mb-1 flex items-center justify-between h-5">
              <span className="text-xs font-medium uppercase tracking-wide text-gray-500 dark:text-gray-400">
                Code
              </span>
              <span className="text-xs text-gray-400 dark:text-gray-500">
                {values.body.length.toLocaleString()} / 65,536
              </span>
            </div>
            <textarea
              id="template-body"
              value={values.body}
              onChange={(e) => handleChange('body', e.target.value)}
              onBlur={() => handleBlur('body')}
              placeholder="Enter HTML template body..."
              maxLength={65536}
              aria-invalid={touched.body && errors.body ? 'true' : undefined}
              aria-describedby={touched.body && errors.body ? 'template-body-error' : undefined}
              style={{ height: '500px' }}
              className={cn(
                'block w-full rounded-md border px-3 py-2 text-sm font-mono shadow-sm transition-colors placeholder:text-gray-400 focus:outline-none focus:ring-2 focus:ring-offset-0 resize-y',
                touched.body && errors.body
                  ? 'border-red-500 focus:border-red-500 focus:ring-red-500 dark:border-red-400'
                  : 'border-gray-300 focus:border-blue-500 focus:ring-blue-500 dark:border-gray-600 dark:focus:border-blue-400 dark:focus:ring-blue-400',
                'bg-white text-gray-900 dark:bg-gray-800 dark:text-gray-100'
              )}
            />
            {touched.body && errors.body && (
              <p
                id="template-body-error"
                className="mt-1 text-sm text-red-600 dark:text-red-400"
                role="alert"
              >
                {errors.body}
              </p>
            )}
          </div>

          {/* Live Preview */}
          <div className="flex flex-col">
            <div className="mb-1 flex items-center h-5">
              <span className="text-xs font-medium uppercase tracking-wide text-gray-500 dark:text-gray-400">
                Preview
              </span>
            </div>
            <div className="rounded-md border border-gray-300 dark:border-gray-600 bg-white overflow-hidden" style={{ height: '500px' }}>
              {values.body.trim() ? (
                <LivePreviewIframe html={values.body} />
              ) : (
                <div className="flex h-full items-center justify-center text-sm text-gray-400 dark:text-gray-500">
                  Start typing HTML to see a live preview
                </div>
              )}
            </div>
          </div>
        </div>
      </div>

      <div className="flex justify-end">
        <Button type="submit" disabled={submitDisabled} loading={isSubmitting}>
          {isSubmitting ? 'Saving...' : 'Save Template'}
        </Button>
      </div>
    </form>
  );
}
