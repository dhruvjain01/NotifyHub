import { useEffect, useState } from 'react';
import { Select } from '@/components/ui/Select';
import { listApplications } from '@/api/applicationApi';
import type { Application } from '@/api/types';

interface ApplicationSelectorProps {
  value: string | null;
  onChange: (id: string) => void;
}

export function ApplicationSelector({ value, onChange }: ApplicationSelectorProps) {
  const [applications, setApplications] = useState<Application[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let cancelled = false;

    async function fetchApplications() {
      setLoading(true);
      setError(null);
      try {
        const data = await listApplications();
        if (!cancelled) {
          setApplications(data);
        }
      } catch {
        if (!cancelled) {
          setError('Failed to load applications');
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    }

    fetchApplications();
    return () => {
      cancelled = true;
    };
  }, []);

  const options = applications.map((app) => ({
    value: app.id,
    label: app.name,
  }));

  return (
    <Select
      id="application-selector"
      label="Application"
      options={options}
      value={value ?? ''}
      onChange={(e) => {
        if (e.target.value) {
          onChange(e.target.value);
        }
      }}
      placeholder={loading ? 'Loading applications...' : 'Select an application'}
      disabled={loading}
      error={error ?? undefined}
    />
  );
}
