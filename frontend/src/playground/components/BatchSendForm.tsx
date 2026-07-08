import { useState, useMemo, useCallback, type FormEvent } from 'react';
import { Input } from '@/components/ui/Input';
import { Button } from '@/components/ui/Button';
import { Card } from '@/components/ui/Card';
import { Select } from '@/components/ui/Select';
import { usePlayground } from '../context/PlaygroundContext';
import { extractTemplateVariables } from '../utils/templateVariables';
import { generateCurl } from '../utils/curlGenerator';
import { createPlaygroundClient } from '../api/client';
import { CurlDisplay } from './CurlDisplay';
import { ResponsePanel } from './ResponsePanel';
import type { BatchResponse, CurlRequest, NotificationPriority } from '../api/types';

interface RecipientEntry {
  id: string;
  email: string;
  variables: Record<string, string>;
}

const PRIORITY_OPTIONS = [
  { value: 'LOW', label: 'Low' },
  { value: 'NORMAL', label: 'Normal' },
  { value: 'HIGH', label: 'High' },
  { value: 'URGENT', label: 'Urgent' },
];

let nextId = 1;
function createEmptyRecipient(templateVars: string[]): RecipientEntry {
  const variables: Record<string, string> = {};
  for (const v of templateVars) {
    variables[v] = '';
  }
  return { id: String(nextId++), email: '', variables };
}

/**
 * Form for POST /api/v1/notifications/batch.
 * Uses the selected template from the playground context and shows per-variable
 * inputs for each recipient rather than a raw JSON textarea.
 * Validates: Requirements 6.1, 6.2, 6.3, 6.4, 6.5, 6.6, 6.7, 6.8
 */
export function BatchSendForm() {
  const { selectedTemplate, apiKey } = usePlayground();

  const [priority, setPriority] = useState<NotificationPriority>('NORMAL');
  const [scheduledAt, setScheduledAt] = useState('');
  const [idempotencyKey, setIdempotencyKey] = useState('');
  const [recipients, setRecipients] = useState<RecipientEntry[]>([]);
  const [loading, setLoading] = useState(false);
  const [curl, setCurl] = useState('');
  const [response, setResponse] = useState<BatchResponse | null>(null);
  const [error, setError] = useState<unknown | null>(null);

  // Extract template variable names from the selected template
  const templateVariables = useMemo(() => {
    if (!selectedTemplate) return [];
    return extractTemplateVariables(selectedTemplate);
  }, [selectedTemplate]);

  // Reset recipients when template changes
  useMemo(() => {
    setRecipients([createEmptyRecipient(templateVariables)]);
  }, [templateVariables]);

  const canSubmit = useMemo(() => {
    return recipients.some((r) => r.email.trim().length > 0);
  }, [recipients]);

  const handleAddRecipient = useCallback(() => {
    setRecipients((prev) => [...prev, createEmptyRecipient(templateVariables)]);
  }, [templateVariables]);

  const handleRemoveRecipient = useCallback((id: string) => {
    setRecipients((prev) => prev.filter((r) => r.id !== id));
  }, []);

  const handleRecipientEmailChange = useCallback((id: string, value: string) => {
    setRecipients((prev) =>
      prev.map((r) => (r.id === id ? { ...r, email: value } : r))
    );
  }, []);

  const handleRecipientVariableChange = useCallback(
    (recipientId: string, varName: string, value: string) => {
      setRecipients((prev) =>
        prev.map((r) =>
          r.id === recipientId
            ? { ...r, variables: { ...r.variables, [varName]: value } }
            : r
        )
      );
    },
    []
  );

  const buildRequestBody = () => {
    const recipientsList = recipients
      .filter((r) => r.email.trim().length > 0)
      .map((r) => ({
        email: r.email.trim(),
        variables: r.variables,
      }));

    const body: Record<string, unknown> = {
      templateName: selectedTemplate!.name,
      recipients: recipientsList,
      priority,
    };

    if (scheduledAt) {
      body.scheduledAt = new Date(scheduledAt).toISOString();
    }

    return body;
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (!apiKey || !selectedTemplate || !canSubmit) return;

    setLoading(true);
    setResponse(null);
    setError(null);

    const body = buildRequestBody();

    const baseUrl = import.meta.env.VITE_API_BASE_URL || '';
    const url = `${baseUrl}/api/v1/notifications/batch`;

    const curlRequest: CurlRequest = {
      method: 'POST',
      url,
      headers: {
        'X-API-Key': apiKey,
        'Content-Type': 'application/json',
        ...(idempotencyKey.trim() ? { 'X-Idempotency-Key': idempotencyKey.trim() } : {}),
      },
      body,
    };

    setCurl(generateCurl(curlRequest));

    try {
      const client = createPlaygroundClient(apiKey);
      const headers = idempotencyKey.trim()
        ? { 'X-Idempotency-Key': idempotencyKey.trim() }
        : undefined;
      const res = await client.post<BatchResponse>('/api/v1/notifications/batch', body, { headers });
      setResponse(res.data);
    } catch (err: unknown) {
      if (err && typeof err === 'object' && 'response' in err) {
        const axiosErr = err as { response?: { data?: unknown } };
        setError(axiosErr.response?.data ?? { message: 'Request failed' });
      } else {
        setError({ message: 'Network error. Please check your connection.' });
      }
    } finally {
      setLoading(false);
    }
  };

  if (!selectedTemplate) {
    return (
      <Card title="Batch Send">
        <p className="text-sm text-gray-500 dark:text-gray-400">
          Select a template in the Setup tab to enable batch sending.
        </p>
      </Card>
    );
  }

  return (
    <Card title="Batch Send">
      <form onSubmit={handleSubmit} className="space-y-4">
        <Input
          id="batch-template-name"
          label="Template"
          type="text"
          value={selectedTemplate.name}
          readOnly
          disabled
        />

        <Select
          id="batch-priority"
          label="Priority"
          options={PRIORITY_OPTIONS}
          value={priority}
          onChange={(e) => setPriority(e.target.value as NotificationPriority)}
        />

        <Input
          id="batch-scheduled-at"
          label="Scheduled At (optional)"
          type="datetime-local"
          value={scheduledAt}
          onChange={(e) => setScheduledAt(e.target.value)}
        />

        <Input
          id="batch-idempotency-key"
          label="Idempotency Key (optional)"
          type="text"
          placeholder="e.g. campaign-july-2025"
          value={idempotencyKey}
          onChange={(e) => setIdempotencyKey(e.target.value)}
        />

        <fieldset className="space-y-3">
          <legend className="text-sm font-medium text-gray-700 dark:text-gray-300">
            Recipients
          </legend>

          {recipients.map((recipient, index) => (
            <div
              key={recipient.id}
              className="rounded-md border border-gray-200 p-3 dark:border-gray-700"
            >
              <div className="flex items-center justify-between mb-2">
                <span className="text-xs font-medium text-gray-500 dark:text-gray-400">
                  Recipient {index + 1}
                </span>
                {recipients.length > 1 && (
                  <Button
                    type="button"
                    variant="ghost"
                    size="sm"
                    onClick={() => handleRemoveRecipient(recipient.id)}
                    aria-label={`Remove recipient ${index + 1}`}
                  >
                    Remove
                  </Button>
                )}
              </div>

              <div className="space-y-2">
                <Input
                  id={`batch-recipient-email-${recipient.id}`}
                  label="Email"
                  type="email"
                  placeholder="user@example.com"
                  value={recipient.email}
                  onChange={(e) =>
                    handleRecipientEmailChange(recipient.id, e.target.value)
                  }
                />

                {templateVariables.length > 0 &&
                  templateVariables.map((varName) => (
                    <Input
                      key={varName}
                      id={`batch-recipient-var-${recipient.id}-${varName}`}
                      label={varName}
                      type="text"
                      placeholder={`Value for {{${varName}}}`}
                      value={recipient.variables[varName] || ''}
                      onChange={(e) =>
                        handleRecipientVariableChange(
                          recipient.id,
                          varName,
                          e.target.value
                        )
                      }
                    />
                  ))}
              </div>
            </div>
          ))}

          <Button type="button" variant="secondary" size="sm" onClick={handleAddRecipient}>
            + Add Recipient
          </Button>
        </fieldset>

        <Button type="submit" loading={loading} disabled={!apiKey || !canSubmit || loading}>
          Send Batch
        </Button>
      </form>

      {curl && (
        <div className="mt-6 space-y-4">
          <CurlDisplay curl={curl} />
          <ResponsePanel response={response} error={error} />
        </div>
      )}
    </Card>
  );
}
