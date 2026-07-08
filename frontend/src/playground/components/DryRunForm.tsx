import { useState, useMemo, type FormEvent } from 'react';
import { Input } from '@/components/ui/Input';
import { Button } from '@/components/ui/Button';
import { Card } from '@/components/ui/Card';
import { usePlayground } from '../context/PlaygroundContext';
import { extractTemplateVariables } from '../utils/templateVariables';
import { generateCurl } from '../utils/curlGenerator';
import { createPlaygroundClient } from '../api/client';
import { CurlDisplay } from './CurlDisplay';
import { ResponsePanel } from './ResponsePanel';
import type { CurlRequest, DryRunResponse } from '../api/types';

/**
 * Form for POST /api/v1/notifications/dry-run.
 * Displays recipient + dynamic template variable inputs, then shows rendered subject/body.
 * Validates: Requirements 5.1, 5.2, 5.3, 5.4, 5.5
 */
export function DryRunForm() {
  const { selectedTemplate, apiKey } = usePlayground();

  const [recipient, setRecipient] = useState('');
  const [variables, setVariables] = useState<Record<string, string>>({});
  const [loading, setLoading] = useState(false);
  const [curl, setCurl] = useState('');
  const [response, setResponse] = useState<DryRunResponse | null>(null);
  const [error, setError] = useState<unknown | null>(null);

  const templateVariables = useMemo(() => {
    if (!selectedTemplate) return [];
    return extractTemplateVariables(selectedTemplate);
  }, [selectedTemplate]);

  const handleVariableChange = (name: string, value: string) => {
    setVariables((prev) => ({ ...prev, [name]: value }));
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (!apiKey || !selectedTemplate) return;

    setLoading(true);
    setResponse(null);
    setError(null);

    const body = {
      recipient,
      templateName: selectedTemplate.name,
      variables,
    };

    const baseUrl = import.meta.env.VITE_API_BASE_URL || '';
    const url = `${baseUrl}/api/v1/notifications/dry-run`;

    const curlRequest: CurlRequest = {
      method: 'POST',
      url,
      headers: {
        'X-API-Key': apiKey,
        'Content-Type': 'application/json',
      },
      body,
    };

    setCurl(generateCurl(curlRequest));

    try {
      const client = createPlaygroundClient(apiKey);
      const res = await client.post<DryRunResponse>('/api/v1/notifications/dry-run', body);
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
      <Card title="Dry Run">
        <p className="text-sm text-gray-500 dark:text-gray-400">
          Select a template in the Setup tab to use the dry-run feature.
        </p>
      </Card>
    );
  }

  return (
    <Card title="Dry Run">
      <form onSubmit={handleSubmit} className="space-y-4">
        <Input
          id="dry-run-recipient"
          label="Recipient Email"
          type="email"
          placeholder="user@example.com"
          value={recipient}
          onChange={(e) => setRecipient(e.target.value)}
          required
        />

        <Input
          id="dry-run-template"
          label="Template"
          value={selectedTemplate.name}
          readOnly
          disabled
        />

        {templateVariables.length > 0 && (
          <fieldset className="space-y-3">
            <legend className="text-sm font-medium text-gray-700 dark:text-gray-300">
              Template Variables
            </legend>
            {templateVariables.map((varName) => (
              <Input
                key={varName}
                id={`dry-run-var-${varName}`}
                label={varName}
                placeholder={`Value for {{${varName}}}`}
                value={variables[varName] || ''}
                onChange={(e) => handleVariableChange(varName, e.target.value)}
              />
            ))}
          </fieldset>
        )}

        <Button type="submit" loading={loading} disabled={!apiKey}>
          Run Dry Run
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
