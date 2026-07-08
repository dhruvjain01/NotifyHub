/**
 * Merges class name strings, filtering out falsy values.
 * A lightweight alternative to clsx/classnames.
 *
 * @example
 * cn('px-4', isActive && 'bg-blue-500', disabled && 'opacity-50')
 * // => 'px-4 bg-blue-500' (if isActive=true, disabled=false)
 */
export function cn(...inputs: (string | boolean | undefined | null)[]): string {
  return inputs.filter(Boolean).join(' ');
}
