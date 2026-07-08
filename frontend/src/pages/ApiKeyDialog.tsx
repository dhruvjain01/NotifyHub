import { useState } from 'react';
import { Copy, Check } from 'lucide-react';
import { Modal } from '@/components/ui/Modal';
import { Button } from '@/components/ui/Button';

interface ApiKeyDialogProps {
  isOpen: boolean;
  onClose: () => void;
  appId: string;
  apiKey: string;
}

export function ApiKeyDialog({ isOpen, onClose, appId, apiKey }: ApiKeyDialogProps) {
  const [copied, setCopied] = useState(false);

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(apiKey);
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    } catch {
      // Fallback: select text for manual copy
    }
  };

  const handleClose = () => {
    setCopied(false);
    onClose();
  };

  return (
    <Modal isOpen={isOpen} onClose={handleClose} title="Application Registered">
      <div className="space-y-4">
        <div className="rounded-md bg-gray-50 p-4 dark:bg-gray-700/50">
          <div className="mb-3">
            <p className="text-sm font-medium text-gray-600 dark:text-gray-400">Application ID</p>
            <p className="mt-1 font-mono text-sm text-gray-900 dark:text-gray-100 break-all">
              {appId}
            </p>
          </div>
          <div>
            <p className="text-sm font-medium text-gray-600 dark:text-gray-400">API Key</p>
            <p className="mt-1 font-mono text-sm text-gray-900 dark:text-gray-100 break-all">
              {apiKey}
            </p>
          </div>
        </div>

        <Button variant="secondary" onClick={handleCopy} fullWidth>
          {copied ? (
            <>
              <Check className="mr-2 h-4 w-4" aria-hidden="true" />
              Copied!
            </>
          ) : (
            <>
              <Copy className="mr-2 h-4 w-4" aria-hidden="true" />
              Copy API Key
            </>
          )}
        </Button>

        <div className="rounded-md border border-amber-200 bg-amber-50 p-3 dark:border-amber-800 dark:bg-amber-900/30">
          <p className="text-sm font-medium text-amber-800 dark:text-amber-200">
            ⚠️ This key will not be shown again. Make sure to copy it now.
          </p>
        </div>

        <div className="flex justify-end pt-2">
          <Button onClick={handleClose}>Close</Button>
        </div>
      </div>
    </Modal>
  );
}
