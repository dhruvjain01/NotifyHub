import { useState, useCallback } from 'react';
import { AlertCircle, ChevronDown, ChevronRight } from 'lucide-react';
import { usePlayground } from '../context/PlaygroundContext';
import { SubmitNotificationForm } from './SubmitNotificationForm';
import { DryRunForm } from './DryRunForm';
import { BatchSendForm } from './BatchSendForm';
import { NotificationList } from './NotificationList';
import { NotificationDetail } from './NotificationDetail';

interface CollapsibleSectionProps {
  title: string;
  defaultOpen?: boolean;
  children: React.ReactNode;
}

function CollapsibleSection({ title, defaultOpen = false, children }: CollapsibleSectionProps) {
  const [isOpen, setIsOpen] = useState(defaultOpen);

  return (
    <div className="rounded-lg border border-gray-200 dark:border-gray-700">
      <button
        type="button"
        onClick={() => setIsOpen(!isOpen)}
        className="flex w-full items-center justify-between rounded-t-lg bg-gray-50 px-4 py-3 text-left text-sm font-semibold text-gray-900 hover:bg-gray-100 dark:bg-gray-800 dark:text-gray-100 dark:hover:bg-gray-750"
        aria-expanded={isOpen}
      >
        {title}
        {isOpen ? (
          <ChevronDown className="h-4 w-4 text-gray-500" aria-hidden="true" />
        ) : (
          <ChevronRight className="h-4 w-4 text-gray-500" aria-hidden="true" />
        )}
      </button>
      {isOpen && <div className="p-4">{children}</div>}
    </div>
  );
}

/**
 * Container component for the API Explorer tab.
 * Orchestrates all Explorer sub-components and manages notification detail selection state.
 * Shows a "Complete setup first" prompt when no application is selected.
 * Validates: Requirements 2.5
 */
export function ExplorerTab() {
  const { isReady } = usePlayground();
  const [selectedNotificationId, setSelectedNotificationId] = useState<string | null>(null);

  const handleSelectNotification = useCallback((id: string) => {
    setSelectedNotificationId(id);
  }, []);

  const handleBackToList = useCallback(() => {
    setSelectedNotificationId(null);
  }, []);

  if (!isReady) {
    return (
      <div className="flex flex-col items-center justify-center py-16">
        <AlertCircle className="h-12 w-12 text-gray-400 dark:text-gray-500" aria-hidden="true" />
        <p className="mt-4 text-center text-gray-600 dark:text-gray-400">
          Complete setup first — select an application in the Setup tab.
        </p>
      </div>
    );
  }

  return (
    <div className="space-y-4">
      <CollapsibleSection title="Submit Notification" defaultOpen>
        <SubmitNotificationForm />
      </CollapsibleSection>

      <CollapsibleSection title="Dry Run">
        <DryRunForm />
      </CollapsibleSection>

      <CollapsibleSection title="Batch Send">
        <BatchSendForm />
      </CollapsibleSection>

      <CollapsibleSection title="Notifications" defaultOpen>
        {selectedNotificationId ? (
          <NotificationDetail
            notificationId={selectedNotificationId}
            onBack={handleBackToList}
          />
        ) : (
          <NotificationList
            onSelectNotification={handleSelectNotification}
          />
        )}
      </CollapsibleSection>
    </div>
  );
}
