import { useState, useCallback } from 'react';
import { Copy, Check } from 'lucide-react';
import { Button } from '@/components/ui/Button';

interface CurlDisplayProps {
  curl: string;
}

/**
 * Read-only code block displaying a formatted curl command with copy-to-clipboard.
 * Validates: Requirements 11.1, 11.4, 11.5
 */
export function CurlDisplay({ curl }: CurlDisplayProps) {
  const [copied, setCopied] = useState(false);

  const handleCopy = useCallback(async () => {
    try {
      await navigator.clipboard.writeText(curl);
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    } catch {
      // Fallback: clipboard API not available
    }
  }, [curl]);

  if (!curl) return null;

  return (
    <div className="relative rounded-md border border-gray-200 dark:border-gray-700">
      <div className="flex items-center justify-between border-b border-gray-200 bg-gray-50 px-4 py-2 dark:border-gray-700 dark:bg-gray-800">
        <span className="text-xs font-medium text-gray-500 dark:text-gray-400">cURL</span>
        <Button
          variant="ghost"
          size="sm"
          onClick={handleCopy}
          aria-label={copied ? 'Copied' : 'Copy curl command'}
        >
          {copied ? (
            <>
              <Check className="mr-1 h-3.5 w-3.5 text-green-500" aria-hidden="true" />
              <span className="text-xs text-green-600 dark:text-green-400">Copied</span>
            </>
          ) : (
            <>
              <Copy className="mr-1 h-3.5 w-3.5" aria-hidden="true" />
              <span className="text-xs">Copy</span>
            </>
          )}
        </Button>
      </div>
      <pre className="overflow-x-auto bg-gray-900 p-4 text-sm dark:bg-gray-950">
        <code className="font-mono text-gray-100 whitespace-pre-wrap break-all">{curl}</code>
      </pre>
    </div>
  );
}
