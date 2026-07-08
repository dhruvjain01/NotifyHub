import { useEffect, useState } from 'react';
import { History } from 'lucide-react';
import { type TemplateResponse } from '../../api/types';
import { getTemplateVersions } from '../../api/templateApi';
import { Skeleton } from '../ui/Skeleton';
import { ErrorState } from '../ui/ErrorState';

interface VersionHistoryPanelProps {
  templateId: string;
}

function truncate(text: string, maxLength: number): string {
  if (text.length <= maxLength) return text;
  return text.slice(0, maxLength) + '…';
}

function formatDate(dateString: string): string {
  const date = new Date(dateString);
  return date.toLocaleDateString(undefined, {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
}

export function VersionHistoryPanel({ templateId }: VersionHistoryPanelProps) {
  const [versions, setVersions] = useState<TemplateResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [selectedVersion, setSelectedVersion] = useState<TemplateResponse | null>(null);

  const fetchVersions = async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await getTemplateVersions(templateId);
      const sorted = [...data].sort((a, b) => b.version - a.version);
      setVersions(sorted);
    } catch {
      setError('Failed to load version history');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchVersions();
  }, [templateId]);

  if (loading) {
    return (
      <div className="rounded-lg border border-gray-200 bg-white p-4 shadow-sm dark:border-gray-700 dark:bg-gray-800">
        <h3 className="mb-4 text-lg font-semibold text-gray-900 dark:text-gray-100 flex items-center gap-2">
          <History className="h-5 w-5" aria-hidden="true" />
          Version History
        </h3>
        <Skeleton rows={4} className="h-10 w-full" />
      </div>
    );
  }

  if (error) {
    return (
      <div className="rounded-lg border border-gray-200 bg-white p-4 shadow-sm dark:border-gray-700 dark:bg-gray-800">
        <h3 className="mb-4 text-lg font-semibold text-gray-900 dark:text-gray-100 flex items-center gap-2">
          <History className="h-5 w-5" aria-hidden="true" />
          Version History
        </h3>
        <ErrorState message={error} onRetry={fetchVersions} />
      </div>
    );
  }

  return (
    <div className="rounded-lg border border-gray-200 bg-white p-4 shadow-sm dark:border-gray-700 dark:bg-gray-800">
      <h3 className="mb-4 text-lg font-semibold text-gray-900 dark:text-gray-100 flex items-center gap-2">
        <History className="h-5 w-5" aria-hidden="true" />
        Version History
      </h3>

      <ul className="space-y-1" role="list" aria-label="Template versions">
        {versions.map((version) => (
          <li key={version.id}>
            <button
              type="button"
              onClick={() =>
                setSelectedVersion(
                  selectedVersion?.id === version.id ? null : version
                )
              }
              className={`w-full text-left rounded-md px-3 py-2 text-sm transition-colors ${
                selectedVersion?.id === version.id
                  ? 'bg-blue-50 border border-blue-200 dark:bg-blue-900/20 dark:border-blue-700'
                  : 'hover:bg-gray-50 dark:hover:bg-gray-700/50'
              }`}
              aria-expanded={selectedVersion?.id === version.id}
              aria-label={`Version ${version.version}`}
            >
              <div className="flex items-center justify-between">
                <span className="font-medium text-gray-900 dark:text-gray-100">
                  v{version.version}
                </span>
                <span className="text-xs text-gray-500 dark:text-gray-400">
                  {formatDate(version.updatedAt)}
                </span>
              </div>
              <p className="mt-0.5 text-xs text-gray-600 dark:text-gray-300 truncate">
                {truncate(version.subject, 60)}
              </p>
            </button>

            {selectedVersion?.id === version.id && (
              <div className="mt-2 ml-3 rounded-md border border-gray-200 bg-gray-50 p-3 dark:border-gray-600 dark:bg-gray-700/50">
                <div className="mb-2">
                  <span className="text-xs font-medium text-gray-500 dark:text-gray-400 uppercase tracking-wide">
                    Subject
                  </span>
                  <p className="mt-1 text-sm text-gray-900 dark:text-gray-100">
                    {version.subject}
                  </p>
                </div>
                <div>
                  <span className="text-xs font-medium text-gray-500 dark:text-gray-400 uppercase tracking-wide">
                    Body
                  </span>
                  <pre className="mt-1 whitespace-pre-wrap break-words text-xs text-gray-800 dark:text-gray-200 font-mono bg-white dark:bg-gray-800 rounded border border-gray-200 dark:border-gray-600 p-2 max-h-48 overflow-y-auto">
                    {version.body}
                  </pre>
                </div>
              </div>
            )}
          </li>
        ))}
      </ul>
    </div>
  );
}
