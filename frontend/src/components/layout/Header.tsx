import { Sun, Moon, LogOut, Menu } from 'lucide-react';
import { useAuth } from '@/auth/useAuth';
import { useTheme } from '@/theme/useTheme';
import { cn } from '@/utils/cn';

interface HeaderProps {
  onMenuToggle: () => void;
}

export function Header({ onMenuToggle }: HeaderProps) {
  const { user, logout } = useAuth();
  const { theme, toggleTheme } = useTheme();

  return (
    <header className="fixed top-0 z-30 flex h-16 w-full items-center justify-between border-b border-gray-200 bg-white px-4 dark:border-gray-700 dark:bg-gray-900 md:pl-72">
      <div className="flex items-center gap-3">
        <button
          type="button"
          onClick={onMenuToggle}
          className={cn(
            'rounded-md p-2 text-gray-600 hover:bg-gray-100 dark:text-gray-400 dark:hover:bg-gray-800 md:hidden'
          )}
          aria-label="Open navigation menu"
        >
          <Menu className="h-5 w-5" aria-hidden="true" />
        </button>
        <div className="flex h-7 w-7 shrink-0 items-center justify-center rounded-lg bg-gray-900 dark:bg-gray-700 md:hidden">
          <img src="/logo.png" alt="NotifyHub" className="h-5 w-5 rounded object-cover" />
        </div>
        <span className="text-lg font-bold text-gray-900 dark:text-white md:hidden">NotifyHub</span>
      </div>

      <div className="flex items-center gap-3">
        {user && (
          <span className="hidden text-sm text-gray-600 dark:text-gray-400 sm:inline">
            {user}
          </span>
        )}
        <button
          type="button"
          onClick={toggleTheme}
          className="rounded-md p-2 text-gray-600 hover:bg-gray-100 dark:text-gray-400 dark:hover:bg-gray-800"
          aria-label={theme === 'dark' ? 'Switch to light mode' : 'Switch to dark mode'}
        >
          {theme === 'dark' ? (
            <Sun className="h-5 w-5" aria-hidden="true" />
          ) : (
            <Moon className="h-5 w-5" aria-hidden="true" />
          )}
        </button>
        <button
          type="button"
          onClick={logout}
          className="rounded-md p-2 text-gray-600 hover:bg-gray-100 dark:text-gray-400 dark:hover:bg-gray-800"
          aria-label="Log out"
        >
          <LogOut className="h-5 w-5" aria-hidden="true" />
        </button>
      </div>
    </header>
  );
}
