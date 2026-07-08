import { useCallback, useRef, useState } from 'react';
import { Toast, ToastContext, ToastOptions } from './ToastContext';
import { ToastContainer } from './ToastContainer';

const MAX_TOASTS = 5;

const AUTO_DISMISS_MS: Record<string, number> = {
  success: 3000,
  error: 5000,
  info: 3000,
};

let toastCounter = 0;

export function ToastProvider({ children }: { children: React.ReactNode }) {
  const [toasts, setToasts] = useState<Toast[]>([]);
  const timersRef = useRef<Map<number, ReturnType<typeof setTimeout>>>(new Map());

  const removeToast = useCallback((id: number) => {
    setToasts((prev) => prev.filter((t) => t.id !== id));
    const timer = timersRef.current.get(id);
    if (timer) {
      clearTimeout(timer);
      timersRef.current.delete(id);
    }
  }, []);

  const showToast = useCallback(
    (options: ToastOptions) => {
      const id = ++toastCounter;
      const newToast: Toast = { id, type: options.type, message: options.message };

      setToasts((prev) => {
        const updated = [...prev, newToast];
        // If exceeding max, dismiss the oldest
        if (updated.length > MAX_TOASTS) {
          const oldest = updated[0];
          const timer = timersRef.current.get(oldest.id);
          if (timer) {
            clearTimeout(timer);
            timersRef.current.delete(oldest.id);
          }
          return updated.slice(updated.length - MAX_TOASTS);
        }
        return updated;
      });

      // Set auto-dismiss timer
      const duration = AUTO_DISMISS_MS[options.type] ?? 3000;
      const timer = setTimeout(() => {
        removeToast(id);
      }, duration);
      timersRef.current.set(id, timer);
    },
    [removeToast]
  );

  return (
    <ToastContext.Provider value={{ showToast }}>
      {children}
      <ToastContainer toasts={toasts} onDismiss={removeToast} />
    </ToastContext.Provider>
  );
}
