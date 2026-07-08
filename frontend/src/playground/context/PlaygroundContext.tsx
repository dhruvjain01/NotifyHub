import { createContext, useCallback, useContext, useMemo, useState } from 'react';
import type { Application, TemplateResponse } from '../../api/types';
import type { PlaygroundContextValue } from '../api/types';

const PlaygroundContext = createContext<PlaygroundContextValue | undefined>(undefined);

export function PlaygroundProvider({ children }: { children: React.ReactNode }) {
  const [selectedApp, setSelectedApp] = useState<Application | null>(null);
  const [apiKey, setApiKey] = useState<string | null>(null);
  const [selectedTemplate, setSelectedTemplate] = useState<TemplateResponse | null>(null);

  const handleSetSelectedApp = useCallback((app: Application | null) => {
    setSelectedApp(app);
  }, []);

  const handleSetApiKey = useCallback((key: string | null) => {
    setApiKey(key);
  }, []);

  const handleSetSelectedTemplate = useCallback((template: TemplateResponse | null) => {
    setSelectedTemplate(template);
  }, []);

  const isReady = !!selectedApp && !!apiKey;

  const value = useMemo<PlaygroundContextValue>(
    () => ({
      selectedApp,
      apiKey,
      selectedTemplate,
      setSelectedApp: handleSetSelectedApp,
      setApiKey: handleSetApiKey,
      setSelectedTemplate: handleSetSelectedTemplate,
      isReady,
    }),
    [selectedApp, apiKey, selectedTemplate, handleSetSelectedApp, handleSetApiKey, handleSetSelectedTemplate, isReady]
  );

  return <PlaygroundContext.Provider value={value}>{children}</PlaygroundContext.Provider>;
}

export function usePlayground(): PlaygroundContextValue {
  const context = useContext(PlaygroundContext);
  if (!context) {
    throw new Error('usePlayground must be used within a PlaygroundProvider');
  }
  return context;
}
