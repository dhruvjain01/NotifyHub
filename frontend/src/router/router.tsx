import { lazy, Suspense } from 'react';
import { createBrowserRouter } from 'react-router-dom';
import { AuthLayout } from './AuthLayout';
import { ProtectedRoute } from './ProtectedRoute';
import { AppShell } from '@/components/layout/AppShell';
import LoginPage from '@/pages/auth/LoginPage';
import RegisterPage from '@/pages/auth/RegisterPage';
import NotFoundPage from '@/pages/NotFoundPage';

const DashboardPage = lazy(() => import('@/pages/DashboardPage'));
const ApplicationsPage = lazy(() => import('@/pages/ApplicationsPage'));
const ApplicationDetailPage = lazy(() => import('@/pages/ApplicationDetailPage'));
const TemplatesPage = lazy(() => import('@/pages/TemplatesPage'));
const TemplateCreatePage = lazy(() => import('@/pages/TemplateCreatePage'));
const TemplateEditPage = lazy(() => import('@/pages/TemplateEditPage'));
const AuditLogsPage = lazy(() => import('@/pages/AuditLogsPage'));
const PlaygroundPage = lazy(() => import('../playground/PlaygroundPage'));

function SuspenseWrapper({ children }: { children: React.ReactNode }) {
  return (
    <Suspense
      fallback={
        <div className="flex h-64 items-center justify-center">
          <div className="h-8 w-8 animate-spin rounded-full border-4 border-blue-600 border-t-transparent" />
        </div>
      }
    >
      {children}
    </Suspense>
  );
}

export const router = createBrowserRouter([
  {
    element: <AuthLayout />,
    errorElement: (
      <div className="flex min-h-screen items-center justify-center bg-gray-50 dark:bg-gray-950">
        <div className="text-center">
          <p className="text-6xl font-bold text-red-500">Oops</p>
          <h1 className="mt-4 text-xl font-bold text-gray-900 dark:text-gray-100">
            Something went wrong
          </h1>
          <p className="mt-2 text-gray-600 dark:text-gray-400">
            An unexpected error occurred.
          </p>
          <a
            href="/"
            className="mt-6 inline-flex items-center rounded-md bg-blue-600 px-4 py-2 text-sm font-medium text-white hover:bg-blue-700"
          >
            Back to Dashboard
          </a>
        </div>
      </div>
    ),
    children: [
      { path: '/login', element: <LoginPage /> },
      { path: '/register', element: <RegisterPage /> },
      {
        element: <ProtectedRoute />,
        children: [
          {
            element: <AppShell />,
            children: [
              {
                index: true,
                element: (
                  <SuspenseWrapper>
                    <DashboardPage />
                  </SuspenseWrapper>
                ),
              },
              {
                path: 'applications',
                element: (
                  <SuspenseWrapper>
                    <ApplicationsPage />
                  </SuspenseWrapper>
                ),
              },
              {
                path: 'applications/:id',
                element: (
                  <SuspenseWrapper>
                    <ApplicationDetailPage />
                  </SuspenseWrapper>
                ),
              },
              {
                path: 'templates',
                element: (
                  <SuspenseWrapper>
                    <TemplatesPage />
                  </SuspenseWrapper>
                ),
              },
              {
                path: 'templates/create',
                element: (
                  <SuspenseWrapper>
                    <TemplateCreatePage />
                  </SuspenseWrapper>
                ),
              },
              {
                path: 'templates/:id/edit',
                element: (
                  <SuspenseWrapper>
                    <TemplateEditPage />
                  </SuspenseWrapper>
                ),
              },
              {
                path: 'audit',
                element: (
                  <SuspenseWrapper>
                    <AuditLogsPage />
                  </SuspenseWrapper>
                ),
              },
              {
                path: 'playground',
                element: (
                  <SuspenseWrapper>
                    <PlaygroundPage />
                  </SuspenseWrapper>
                ),
              },
              {
                path: '*',
                element: <NotFoundPage />,
              },
            ],
          },
        ],
      },
      {
        path: '*',
        element: <NotFoundPage />,
      },
    ],
  },
]);
