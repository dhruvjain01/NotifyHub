import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { listApplications, rotateKey } from '@/api/applicationApi';
import { listTemplates } from '@/api/templateApi';
import type { Application, TemplateResponse } from '@/api/types';
import { Card } from '@/components/ui/Card';
import { Select } from '@/components/ui/Select';
import { Skeleton } from '@/components/ui/Skeleton';
import { ErrorState } from '@/components/ui/ErrorState';
import { usePlayground } from '../context/PlaygroundContext';

/** Read-only display for the current API key */
function ApiKeyDisplay({ apiKey }: { apiKey: string }) {
  return (
    <div className="w-full">
      <label
        htmlFor="playground-api-key"
        className="mb-1 block text-sm font-medium text-gray-700 dark:text-gray-300"
      >
        API Key
      </label>
      <input
        id="playground-api-key"
        type="text"
        readOnly
        value={apiKey}
        className="block w-full rounded-md border border-gray-300 bg-gray-50 px-3 py-2 font-mono text-sm text-gray-900 shadow-sm dark:border-gray-600 dark:bg-gray-900 dark:text-gray-100"
        aria-label="Application API key"
      />
      <p className="mt-1 text-xs text-gray-500 dark:text-gray-400">
        This key authenticates all playground API requests via the X-API-Key header.
      </p>
    </div>
  );
}

export function SetupTab() {
  const { selectedApp, setSelectedApp, setApiKey, apiKey, setSelectedTemplate, selectedTemplate } = usePlayground();

  const [applications, setApplications] = useState<Application[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [keyLoading, setKeyLoading] = useState(false);
  const [keyError, setKeyError] = useState<string | null>(null);

  const [templates, setTemplates] = useState<TemplateResponse[]>([]);
  const [templatesLoading, setTemplatesLoading] = useState(false);
  const [templatesError, setTemplatesError] = useState<string | null>(null);

  const fetchApplications = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await listApplications();
      // Filter to only active applications
      const active = data.filter((app) => app.status === 'ACTIVE');
      setApplications(active);
    } catch {
      setError('Failed to load applications. Please try again.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchApplications();
  }, [fetchApplications]);

  const fetchTemplates = useCallback(async (applicationId: string) => {
    setTemplatesLoading(true);
    setTemplatesError(null);
    try {
      const data = await listTemplates(applicationId);
      setTemplates(data.filter((t) => t.active));
    } catch {
      setTemplatesError('Failed to load templates. Please try again.');
    } finally {
      setTemplatesLoading(false);
    }
  }, []);

  useEffect(() => {
    if (selectedApp) {
      fetchTemplates(selectedApp.id);
    } else {
      setTemplates([]);
      setSelectedTemplate(null);
    }
  }, [selectedApp, fetchTemplates, setSelectedTemplate]);

  const handleAppChange = useCallback(
    async (e: React.ChangeEvent<HTMLSelectElement>) => {
      const appId = e.target.value;
      if (!appId) {
        setSelectedApp(null);
        setApiKey(null);
        setSelectedTemplate(null);
        setKeyError(null);
        return;
      }

      const app = applications.find((a) => a.id === appId);
      if (!app) return;

      setSelectedApp(app);
      setSelectedTemplate(null);
      setKeyError(null);
      setKeyLoading(true);

      try {
        const result = await rotateKey(app.id);
        setApiKey(result.apiKey);
      } catch {
        setKeyError('Failed to retrieve API key for this application.');
        setApiKey(null);
      } finally {
        setKeyLoading(false);
      }
    },
    [applications, setSelectedApp, setApiKey, setSelectedTemplate]
  );

  const handleTemplateChange = useCallback(
    (e: React.ChangeEvent<HTMLSelectElement>) => {
      const templateId = e.target.value;
      if (!templateId) {
        setSelectedTemplate(null);
        return;
      }

      const template = templates.find((t) => t.id === templateId);
      if (template) {
        setSelectedTemplate(template);
      }
    },
    [templates, setSelectedTemplate]
  );

  return (
    <div className="space-y-6">
      <Card title="Application">
        {loading ? (
          <Skeleton rows={2} className="h-10" />
        ) : error ? (
          <ErrorState message={error} onRetry={fetchApplications} />
        ) : (
          <div className="space-y-4">
            <Select
              id="playground-app-select"
              label="Select Application"
              placeholder="Choose an application..."
              options={applications.map((app) => ({
                value: app.id,
                label: app.name,
              }))}
              value={selectedApp?.id ?? ''}
              onChange={handleAppChange}
            />

            {keyLoading && (
              <Skeleton className="h-10" />
            )}

            {keyError && (
              <p className="text-sm text-red-600 dark:text-red-400" role="alert">
                {keyError}
              </p>
            )}

            {apiKey && !keyLoading && (
              <ApiKeyDisplay apiKey={apiKey} />
            )}
          </div>
        )}
      </Card>

      {selectedApp && (
        <Card title="Template">
          {templatesLoading ? (
            <Skeleton rows={2} className="h-10" />
          ) : templatesError ? (
            <ErrorState message={templatesError} onRetry={() => fetchTemplates(selectedApp.id)} />
          ) : (
            <div className="space-y-4">
              <Select
                id="playground-template-select"
                label="Select Template"
                placeholder="Choose a template..."
                options={templates.map((t) => ({
                  value: t.id,
                  label: t.name,
                }))}
                value={selectedTemplate?.id ?? ''}
                onChange={handleTemplateChange}
              />

              <p className="text-sm text-gray-500 dark:text-gray-400">
                Don't see the template you need?{' '}
                <Link
                  to="/templates/create"
                  className="font-medium text-blue-600 hover:text-blue-500 dark:text-blue-400 dark:hover:text-blue-300"
                >
                  Create a new template
                </Link>
              </p>
            </div>
          )}
        </Card>
      )}
    </div>
  );
}
