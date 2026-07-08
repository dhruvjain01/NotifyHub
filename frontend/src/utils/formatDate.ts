import { format, parseISO } from 'date-fns';

/**
 * Formats an ISO date string into a human-readable format.
 *
 * @param dateString - An ISO 8601 date string (e.g., "2024-01-15T10:30:00Z")
 * @param pattern - A date-fns format pattern (default: "MMM d, yyyy")
 * @returns A formatted date string (e.g., "Jan 15, 2024")
 */
export function formatDate(dateString: string, pattern: string = 'MMM d, yyyy'): string {
  return format(parseISO(dateString), pattern);
}

/**
 * Formats an ISO date string into a human-readable date and time format.
 *
 * @param dateString - An ISO 8601 date string
 * @param pattern - A date-fns format pattern (default: "MMM d, yyyy h:mm a")
 * @returns A formatted date-time string (e.g., "Jan 15, 2024 10:30 AM")
 */
export function formatDateTime(dateString: string, pattern: string = 'MMM d, yyyy h:mm a'): string {
  return format(parseISO(dateString), pattern);
}
