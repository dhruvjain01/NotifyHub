import { Outlet } from 'react-router-dom';
import { AuthProvider } from '@/auth/AuthProvider';

export function AuthLayout() {
  return (
    <AuthProvider>
      <Outlet />
    </AuthProvider>
  );
}
