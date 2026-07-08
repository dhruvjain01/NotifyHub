import { cn } from '@/utils/cn';

interface SkeletonProps {
  /** Custom class for height, width, and rounding */
  className?: string;
  /** Number of skeleton lines to render (renders multiple with spacing) */
  rows?: number;
}

export function Skeleton({ className, rows }: SkeletonProps) {
  if (rows && rows > 1) {
    return (
      <div className="space-y-3" role="status" aria-label="Loading">
        {Array.from({ length: rows }, (_, i) => (
          <div
            key={i}
            className={cn(
              'h-4 animate-pulse rounded bg-gray-200 dark:bg-gray-700',
              className
            )}
          />
        ))}
        <span className="sr-only">Loading...</span>
      </div>
    );
  }

  return (
    <div
      role="status"
      aria-label="Loading"
      className={cn(
        'h-4 w-full animate-pulse rounded bg-gray-200 dark:bg-gray-700',
        className
      )}
    >
      <span className="sr-only">Loading...</span>
    </div>
  );
}
