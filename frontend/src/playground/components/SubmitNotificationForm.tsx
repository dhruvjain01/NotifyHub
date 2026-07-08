import { useCallback, useMemo, useState } from 'react';
import { Send } from 'lucide-react';
import { Button } from '@/components/ui/Button';
import { Card } from '@/components/ui/Card';
import { Input } from '@/components/ui/Input';
import { Select } from '@/components/ui/Select';
import { usePlayground } from '../context/PlaygroundContext';
import { createPlaygroundClient } from '../api/client';
import { generateCurl } from '../utils/curlGenerator';
import { extractTemplateVariables } from '../utils/templateVariables';
import { CurlDisplay } from './CurlDisplay';
import { ResponsePanel } from './ResponsePanel';
import type { CurlRequest, NotificationPriority, SubmitNotificationRequest } from '../api/types';

const PRIORITY_OPTIONS = [
  { value: 'LOW', label: 'Low' },
  { value: 'NORMAL', label: 'Normal' },
  { value: 'HIGH', label: 'High' },
  { value: 'URGENT', label: 'Urgent' },
];

/**
 * Form for submitting a notification via POST /api/v1/notifications.
 * Validates: Requirements 4.1, 4.2, 4.3, 4.4, 4.5, 4.6
 */
export function SubmitNotificationForm() {
  const { selectedTemplate, apiKey } = usePlayground();

  const [recipient, setRecipient] = useState('');
  const [priority, setPriority] = useState<NotificationPriority>('NORMAL');
  const [scheduledAt, setScheduledAt] = useState('');
  const [idempotencyKey, setIdempotencyKey] = useState('');
  const [variables, setVariables] = useState<Record<string, string>>({});
  const [loading, setLoading] = useState(false);
  const [curl, setCurl] = useState('');
  const [response, setResponse] = useState<unknown | null>(null);
  const [error, setError] = useState<unknown | null>(null);

  // Extract template variables from the selected template
  const templateVariables = useMemo(() => {
    if (!selectedTemplate) return [];
    return extractTemplateVariables(selectedTemplate);
  }, [selectedTemplate]);

  const handleVariableChange = useCallback((variableName: string, value: string) => {
    setVariables((prev) => ({ ...prev, [variableName]: value }));
  }, []);

  const handleSubmit = useCallback(
    async (e: React.FormEvent) => {
      e.preventDefault();

      if (!apiKey || !selectedTemplate) return;

      setLoading(true);
      setResponse(null);
      setError(null);

      const requestBody: SubmitNotificationRequest = {
        recipient,
        templateName: selectedTemplate.name,
        variables,
        priority,
      };

      if (scheduledAt) {
        requestBody.scheduledAt = new Date(scheduledAt).toISOString();
      }

      if (idempotencyKey.trim()) {
        requestBody.idempotencyKey = idempotencyKey.trim();
      }

      const baseUrl = import.meta.env.VITE_API_BASE_URL || '';
      const curlRequest: CurlRequest = {
        method: 'POST',
        url: `${baseUrl}/api/v1/notifications`,
        headers: {
          'X-API-Key': apiKey,
          'Content-Type': 'application/json',
        },
        body: requestBody,
      };

      const curlCommand = generateCurl(curlRequest);
      setCurl(curlCommand);

      try {
        const client = createPlaygroundClient(apiKey);
        const res = await client.post('/api/v1/notifications', requestBody);
        setResponse(res.data);
      } catch (err: unknown) {
        if (err && typeof err === 'object' && 'response' in err) {
          const axiosErr = err as { response?: { data?: unknown } };
          setError(axiosErr.response?.data ?? { error: { code: 'NETWORK_ERROR', message: 'Request failed' } });
        } else {
          setError({ error: { code: 'NETWORK_ERROR', message: 'Unable to connect to the server' } });
        }
      } finally {
        setLoading(false);
      }
    },
    [apiKey, selectedTemplate, recipient, variables, priority, scheduledAt, idempotencyKey]
  );

  if (!selectedTemplate) {
    return (
      <Card title="Submit Notification">
        <p className="text-sm text-gray-500 dark:text-gray-400">
          Select a template in the Setup tab to enable notification submission.
        </p>
      </Card>
    );
  }

  return (
    <div className="space-y-4">
      <Card title="Submit Notification">
        <form onSubmit={handleSubmit} className="space-y-4">
          <Input
            id="submit-recipient"
            label="Recipient Email"
            type="email"
            required
            placeholder="recipient@example.com"
            value={recipient}
            onChange={(e) => setRecipient(e.target.value)}
          />

          <Input
            id="submit-template"
            label="Template"
            type="text"
            readOnly
            value={selectedTemplate.name}
          />

          {templateVariables.length > 0 && (
            <fieldset className="space-y-3">
              <legend className="text-sm font-medium text-gray-700 dark:text-gray-300">
                Template Variables
              </legend>
              {templateVariables.map((varName) => (
                <Input
                  key={varName}
                  id={`submit-var-${varName}`}
                  label={varName}
                  type="text"
                  required
                  placeholder={`Value for {{${varName}}}`}
                  value={variables[varName] || ''}
                  onChange={(e) => handleVariableChange(varName, e.target.value)}
                />
              ))}
            </fieldset>
          )}

          <Select
            id="submit-priority"
            label="Priority"
            options={PRIORITY_OPTIONS}
            value={priority}
            onChange={(e) => setPriority(e.target.value as NotificationPriority)}
          />

          <Input
            id="submit-scheduled-at"
            label="Scheduled At (optional)"
            type="datetime-local"
            value={scheduledAt}
            onChange={(e) => setScheduledAt(e.target.value)}
          />

          <Input
            id="submit-idempotency-key"
            label="Idempotency Key (optional)"
            type="text"
            placeholder="unique-key-123"
            value={idempotencyKey}
            onChange={(e) => setIdempotencyKey(e.target.value)}
          />

          <Button type="submit" loading={loading} disabled={!recipient}>
            <Send className="mr-2 h-4 w-4" aria-hidden="true" />
            Send Notification
          </Button>
        </form>
      </Card>

      {curl && <CurlDisplay curl={curl} />}

      {(response !== null || error !== null) && (
        <ResponsePanel response={response} error={error} />
      )}
    </div>
  );
}
