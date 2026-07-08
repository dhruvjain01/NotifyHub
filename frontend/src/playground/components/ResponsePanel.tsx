import { Badge } from '@/components/ui/Badge';

interface ResponsePanelProps {
  response?: unknown | null;
  error?: unknown | null;
}

/** Applies basic syntax highlighting to JSON string via inline spans. */
function highlightJson(json: string): JSX.Element[] {
  // Match JSON keys, string values, numbers, booleans, and null
  const tokenRegex =
    /("(?:\\.|[^"\\])*")\s*:/g;

  const parts: JSX.Element[] = [];
  let lastIndex = 0;
  let match: RegExpExecArray | null;

  // First pass: highlight keys
  const keyPositions: Array<{ start: number; end: number }> = [];
  while ((match = tokenRegex.exec(json)) !== null) {
    keyPositions.push({ start: match.index, end: match.index + match[1].length });
  }

  // Build highlighted output using a value-level regex
  const valueRegex =
    /("(?:\\.|[^"\\])*")(?!\s*:)|\b(true|false)\b|\b(null)\b|\b(-?\d+(?:\.\d+)?(?:[eE][+-]?\d+)?)\b/g;

  // Collect all tokens (keys + values) sorted by position
  const tokens: Array<{ start: number; end: number; type: 'key' | 'string' | 'bool' | 'null' | 'number' }> = [];

  for (const pos of keyPositions) {
    tokens.push({ ...pos, type: 'key' });
  }

  let valueMatch: RegExpExecArray | null;
  while ((valueMatch = valueRegex.exec(json)) !== null) {
    if (valueMatch[1] !== undefined) {
      tokens.push({ start: valueMatch.index, end: valueMatch.index + valueMatch[1].length, type: 'string' });
    } else if (valueMatch[2] !== undefined) {
      tokens.push({ start: valueMatch.index, end: valueMatch.index + valueMatch[2].length, type: 'bool' });
    } else if (valueMatch[3] !== undefined) {
      tokens.push({ start: valueMatch.index, end: valueMatch.index + valueMatch[3].length, type: 'null' });
    } else if (valueMatch[4] !== undefined) {
      tokens.push({ start: valueMatch.index, end: valueMatch.index + valueMatch[4].length, type: 'number' });
    }
  }

  // Remove value tokens that overlap with key tokens
  const keySet = new Set(keyPositions.map((k) => `${k.start}-${k.end}`));
  const filtered = tokens
    .filter((t) => t.type === 'key' || !keySet.has(`${t.start}-${t.end}`))
    .sort((a, b) => a.start - b.start);

  const colorMap: Record<string, string> = {
    key: 'text-purple-300',
    string: 'text-green-300',
    bool: 'text-yellow-300',
    null: 'text-gray-400',
    number: 'text-blue-300',
  };

  lastIndex = 0;
  filtered.forEach((token, i) => {
    if (token.start > lastIndex) {
      parts.push(<span key={`t-${i}`}>{json.slice(lastIndex, token.start)}</span>);
    }
    parts.push(
      <span key={`h-${i}`} className={colorMap[token.type]}>
        {json.slice(token.start, token.end)}
      </span>
    );
    lastIndex = token.end;
  });

  if (lastIndex < json.length) {
    parts.push(<span key="end">{json.slice(lastIndex)}</span>);
  }

  return parts;
}

export function ResponsePanel({ response, error }: ResponsePanelProps) {
  const data = error ?? response;

  if (data === undefined || data === null) {
    return (
      <div className="rounded-lg border border-gray-200 bg-gray-50 p-4 dark:border-gray-700 dark:bg-gray-800">
        <p className="text-sm text-gray-500 dark:text-gray-400">
          No response yet. Submit a request to see the result here.
        </p>
      </div>
    );
  }

  const isError = error !== undefined && error !== null;
  const formatted = JSON.stringify(data, null, 2);

  return (
    <div className="space-y-2">
      <div className="flex items-center gap-2">
        <span className="text-sm font-medium text-gray-700 dark:text-gray-300">Response</span>
        <Badge variant={isError ? 'danger' : 'success'}>
          {isError ? 'Error' : 'Success'}
        </Badge>
      </div>
      <div className="max-h-80 overflow-auto rounded-lg border border-gray-200 bg-gray-900 p-4 dark:border-gray-700">
        <pre className="text-sm leading-relaxed">
          <code className="font-mono text-gray-100">
            {highlightJson(formatted)}
          </code>
        </pre>
      </div>
    </div>
  );
}
