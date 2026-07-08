import { X } from 'lucide-react';
import { cn } from '@/utils/cn';

interface DateRangePickerProps {
  from: string | undefined;
  to: string | undefined;
  onFromChange: (value: string) => void;
  onToChange: (value: string) => void;
  onClear: () => void;
  className?: string;
}

export function DateRangePicker({
  from,
  to,
  onFromChange,
  onToChange,
  onClear,
  className,
}: DateRangePickerProps) {
  return (
    <div className={cn('flex items-end gap-3', className)}>
      <div className="flex flex-col">
        <label
          htmlFor="date-from"
          className="text-xs font-medium text-gray-600 dark:text-gray-400 mb-1"
        >
          From
        </label>
        <input
          id="date-from"
          type="date"
          value={from ?? ''}
          onChange={(e) => onFromChange(e.target.value)}
          className="rounded-md border border-gray-300 bg-white px-3 py-1.5 text-sm text-gray-700 shadow-sm focus:border-blue-500 focus:outline-none focus:ring-1 focus:ring-blue-500 dark:border-gray-600 dark:bg-gray-800 dark:text-gray-200"
        />
      </div>
      <div className="flex flex-col">
        <label
          htmlFor="date-to"
          className="text-xs font-medium text-gray-600 dark:text-gray-400 mb-1"
        >
          To
        </label>
        <input
          id="date-to"
          type="date"
          value={to ?? ''}
          onChange={(e) => onToChange(e.target.value)}
          className="rounded-md border border-gray-300 bg-white px-3 py-1.5 text-sm text-gray-700 shadow-sm focus:border-blue-500 focus:outline-none focus:ring-1 focus:ring-blue-500 dark:border-gray-600 dark:bg-gray-800 dark:text-gray-200"
        />
      </div>
      <button
        type="button"
        onClick={onClear}
        aria-label="Clear date range"
        className="inline-flex items-center justify-center rounded-md p-1.5 text-gray-500 hover:bg-gray-100 hover:text-gray-700 focus:outline-none focus:ring-2 focus:ring-blue-500 dark:text-gray-400 dark:hover:bg-gray-700 dark:hover:text-gray-200"
      >
        <X className="h-4 w-4" aria-hidden="true" />
      </button>
    </div>
  );
}
