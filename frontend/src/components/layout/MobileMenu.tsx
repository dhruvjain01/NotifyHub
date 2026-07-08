import { useEffect, useRef } from 'react';
import { NavLink } from 'react-router-dom';
import { LayoutDashboard, AppWindow, FileText, ScrollText, FlaskConical, ExternalLink, Info, X } from 'lucide-react';
import { cn } from '@/utils/cn';

const navItems = [
  { to: '/', icon: LayoutDashboard, label: 'Dashboard', end: true, info: null },
  { to: '/applications', icon: AppWindow, label: 'Applications', end: false, info: 'Register and manage applications that send notifications via NotifyHub.' },
  { to: '/templates', icon: FileText, label: 'Templates', end: false, info: 'Create and version email templates with variable placeholders.' },
  { to: '/audit', icon: ScrollText, label: 'Audit Logs', end: false, info: 'View a chronological log of all actions performed across the platform.' },
  { to: '/playground', icon: FlaskConical, label: 'Playground', end: false, info: 'Test notification APIs interactively — submit, dry-run, and batch send.' },
];

interface MobileMenuProps {
  isOpen: boolean;
  onClose: () => void;
}

export function MobileMenu({ isOpen, onClose }: MobileMenuProps) {
  const closeButtonRef = useRef<HTMLButtonElement>(null);

  // Handle Escape key to close menu
  useEffect(() => {
    if (!isOpen) return;

    function handleKeyDown(e: KeyboardEvent) {
      if (e.key === 'Escape') {
        e.preventDefault();
        onClose();
      }
    }

    document.addEventListener('keydown', handleKeyDown);
    return () => document.removeEventListener('keydown', handleKeyDown);
  }, [isOpen, onClose]);

  // Focus the close button when menu opens
  useEffect(() => {
    if (isOpen) {
      closeButtonRef.current?.focus();
    }
  }, [isOpen]);

  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-40 lg:hidden" role="dialog" aria-modal="true" aria-label="Navigation menu">
      {/* Backdrop */}
      <div
        className="fixed inset-0 bg-black/50"
        onClick={onClose}
        aria-hidden="true"
      />

      {/* Slide-in panel */}
      <aside className="fixed left-0 top-0 h-full w-64 bg-white shadow-lg dark:bg-gray-900">
        <div className="flex h-16 items-center justify-between border-b border-gray-200 px-6 dark:border-gray-700">
          <div className="flex items-center gap-2">
            <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-gray-900 dark:bg-gray-700">
              <img src="/logo.png" alt="NotifyHub" className="h-6 w-6 rounded object-cover" />
            </div>
            <span className="text-lg font-bold text-gray-900 dark:text-white">NotifyHub</span>
          </div>
          <button
            ref={closeButtonRef}
            type="button"
            onClick={onClose}
            className="rounded-md p-2 text-gray-600 hover:bg-gray-100 dark:text-gray-400 dark:hover:bg-gray-800"
            aria-label="Close navigation menu"
          >
            <X className="h-5 w-5" aria-hidden="true" />
          </button>
        </div>
        <nav className="mt-4 flex flex-col gap-1 px-3" aria-label="Mobile navigation">
          {navItems.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.end}
              onClick={onClose}
              className={({ isActive }) =>
                cn(
                  'group relative flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-colors',
                  isActive
                    ? 'bg-blue-50 text-blue-700 dark:bg-blue-900/30 dark:text-blue-400'
                    : 'text-gray-600 hover:bg-gray-100 dark:text-gray-400 dark:hover:bg-gray-800'
                )
              }
            >
              <item.icon className="h-5 w-5" aria-hidden="true" />
              {item.label}
              {item.info && (
                <span className="group/info ml-auto">
                  <Info className="h-3.5 w-3.5 text-gray-400 dark:text-gray-500" aria-hidden="true" />
                  <span
                    role="tooltip"
                    className="pointer-events-none absolute left-full top-1/2 z-50 ml-2 w-52 -translate-y-1/2 rounded-md bg-gray-900 px-3 py-2 text-xs font-normal text-white opacity-0 shadow-lg transition-opacity group-hover/info:opacity-100 dark:bg-gray-700"
                  >
                    {item.info}
                  </span>
                </span>
              )}
            </NavLink>
          ))}
          <a
            href={`${import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080'}/swagger-ui.html`}
            target="_blank"
            rel="noopener noreferrer"
            className="flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium text-gray-600 transition-colors hover:bg-gray-100 dark:text-gray-400 dark:hover:bg-gray-800"
          >
            <ExternalLink className="h-5 w-5" aria-hidden="true" />
            Swagger UI
          </a>
        </nav>
      </aside>
    </div>
  );
}
