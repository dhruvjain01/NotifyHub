import type { CurlRequest } from '../api/types';

/**
 * Generates a formatted curl command string from a request config.
 */
export function generateCurl(request: CurlRequest): string {
  const parts: string[] = ['curl'];

  // HTTP method
  if (request.method !== 'GET') {
    parts.push(`-X ${request.method}`);
  }

  // URL
  parts.push(`'${request.url}'`);

  // Headers
  for (const [key, value] of Object.entries(request.headers)) {
    parts.push(`-H '${key}: ${value}'`);
  }

  // Body (only for non-GET requests)
  if (request.method !== 'GET' && request.body !== undefined) {
    parts.push(`-d '${JSON.stringify(request.body)}'`);
  }

  return parts.join(' \\\n  ');
}
