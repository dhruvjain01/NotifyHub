import type { TemplateResponse } from '../../api/types';

/**
 * Extracts unique template variable names from a template's subject and body.
 * Variables use the {{variableName}} syntax.
 */
export function extractTemplateVariables(template: TemplateResponse): string[] {
  const regex = /\{\{(\w+)\}\}/g;
  const combined = `${template.subject} ${template.body}`;
  const matches = new Set<string>();
  let match: RegExpExecArray | null;
  while ((match = regex.exec(combined)) !== null) {
    matches.add(match[1]);
  }
  return Array.from(matches);
}
