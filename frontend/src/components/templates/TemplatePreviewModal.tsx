import { useState, useMemo, useCallback, useRef, useEffect } from 'react';
import { Modal } from '@/components/ui/Modal';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/Input';
import { previewTemplate } from '@/api/templateApi';
import type { PreviewResponse } from '@/api/types';

interface TemplatePreviewModalProps {
  templateId: string;
  subject: string;
  body: string;
  open: boolean;
  onClose: () => void;
}

const PLACEHOLDER_REGEX = /\{\{([a-zA-Z_][a-zA-Z0-9_]*)\}\}/g;

export function extractPlaceholders(text: string): string[] {
  const matches = new Set<string>();
  let match: RegExpExecArray | null;
  const regex = new RegExp(PLACEHOLDER_REGEX.source, 'g');
  while ((match = regex.exec(text)) !== null) {
    matches.add(match[1]);
  }
  return Array.from(matches);
}

export function TemplatePreviewModal({
  templateId,
  subject,
  body,
  open,
  onClose,
}: TemplatePreviewModalProps) {
  const placeholders = useMemo(
    () => extractPlaceholders(subject + ' ' + body),
    [subject, body]
  );

  const [variables, setVariables] = useState<Record<string, string>>({});
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [preview, setPreview] = useState<PreviewResponse | null>(null);
  const iframeRef = useRef<HTMLIFrameElement>(null);

  // Initialize variables with placeholder names as default values
  useEffect(() => {
    if (open) {
      const initial: Record<string, string> = {};
      for (const placeholder of placeholders) {
        initial[placeholder] = placeholder;
      }
      setVariables(initial);
      setError(null);
      setPreview(null);
    }
  }, [open, placeholders]);

  // Write rendered body into the sandboxed iframe using srcdoc
  useEffect(() => {
    if (preview?.renderedBody && iframeRef.current) {
      iframeRef.current.srcdoc = preview.renderedBody;
    }
  }, [preview?.renderedBody]);

  const handleVariableChange = useCallback((name: string, value: string) => {
    setVariables((prev) => ({ ...prev, [name]: value }));
  }, []);

  const handlePreview = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const result = await previewTemplate(templateId, variables);
      setPreview(result);
    } catch {
      setError('Failed to generate preview. Please try again.');
      setPreview(null);
    } finally {
      setLoading(false);
    }
  }, [templateId, variables]);

  const hasPlaceholders = placeholders.length > 0;

  return (
    <Modal isOpen={open} onClose={onClose} title="Template Preview" maxWidth="max-w-2xl">
      <div className="space-y-4">
        {hasPlaceholders && (
          <div className="space-y-3">
            <p className="text-sm font-medium text-gray-700 dark:text-gray-300">
              Sample Variables
            </p>
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              {placeholders.map((name) => (
                <Input
                  key={name}
                  id={`preview-var-${name}`}
                  label={name}
                  value={variables[name] ?? ''}
                  onChange={(e) => handleVariableChange(name, e.target.value)}
                />
              ))}
            </div>
          </div>
        )}

        <div className="flex justify-end">
          <Button onClick={handlePreview} loading={loading}>
            Preview
          </Button>
        </div>

        {error && (
          <div className="rounded-md border border-red-200 bg-red-50 p-4 dark:border-red-800 dark:bg-red-900/20">
            <p className="text-sm text-red-700 dark:text-red-400">{error}</p>
            <Button
              variant="secondary"
              size="sm"
              className="mt-2"
              onClick={handlePreview}
              loading={loading}
            >
              Retry
            </Button>
          </div>
        )}

        {preview && (
          <div className="space-y-3 border-t border-gray-200 pt-4 dark:border-gray-700">
            <div>
              <p className="text-xs font-medium uppercase text-gray-500 dark:text-gray-400">
                Subject
              </p>
              <p className="mt-1 text-sm text-gray-900 dark:text-gray-100">
                {preview.renderedSubject}
              </p>
            </div>
            <div>
              <p className="text-xs font-medium uppercase text-gray-500 dark:text-gray-400">
                Body
              </p>
              <iframe
                ref={iframeRef}
                sandbox="allow-same-origin"
                title="Template preview"
                className="mt-1 h-64 w-full rounded-md border border-gray-200 bg-white dark:border-gray-700"
              />
            </div>
          </div>
        )}
      </div>
    </Modal>
  );
}
