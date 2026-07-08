import { type HTMLAttributes, type TdHTMLAttributes, type ThHTMLAttributes } from 'react';
import { cn } from '@/utils/cn';

interface TableProps extends HTMLAttributes<HTMLTableElement> {
  /** Show a loading overlay on the table */
  loading?: boolean;
}

export function Table({ loading, className, children, ...props }: TableProps) {
  return (
    <div className="relative w-full overflow-x-auto rounded-md border border-gray-200 dark:border-gray-700">
      <table
        className={cn('w-full border-collapse text-left text-sm', className)}
        {...props}
      >
        {children}
      </table>
      {loading && (
        <div
          className="absolute inset-0 flex items-center justify-center bg-white/60 dark:bg-gray-900/60"
          aria-label="Loading table data"
        >
          <div className="h-6 w-6 animate-spin rounded-full border-2 border-blue-600 border-t-transparent" />
        </div>
      )}
    </div>
  );
}

export function TableHeader({ className, children, ...props }: HTMLAttributes<HTMLTableSectionElement>) {
  return (
    <thead
      className={cn(
        'bg-gray-50 dark:bg-gray-800',
        className
      )}
      {...props}
    >
      {children}
    </thead>
  );
}

export function TableBody({ className, children, ...props }: HTMLAttributes<HTMLTableSectionElement>) {
  return (
    <tbody
      className={cn('divide-y divide-gray-200 dark:divide-gray-700', className)}
      {...props}
    >
      {children}
    </tbody>
  );
}

export function TableRow({ className, children, ...props }: HTMLAttributes<HTMLTableRowElement>) {
  return (
    <tr
      className={cn(
        'border-b border-gray-200 transition-colors hover:bg-gray-50 dark:border-gray-700 dark:hover:bg-gray-800/50',
        className
      )}
      {...props}
    >
      {children}
    </tr>
  );
}

export function TableHead({ className, children, ...props }: ThHTMLAttributes<HTMLTableCellElement>) {
  return (
    <th
      className={cn(
        'px-4 py-3 text-xs font-medium uppercase tracking-wider text-gray-500 dark:text-gray-400',
        className
      )}
      {...props}
    >
      {children}
    </th>
  );
}

export function TableCell({ className, children, ...props }: TdHTMLAttributes<HTMLTableCellElement>) {
  return (
    <td
      className={cn(
        'px-4 py-3 text-gray-700 dark:text-gray-300',
        className
      )}
      {...props}
    >
      {children}
    </td>
  );
}
