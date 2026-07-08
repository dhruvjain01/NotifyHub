import { useCallback, useEffect, useRef, useState, type ReactNode } from 'react';
import { useNavigate } from 'react-router-dom';
import { AuthContext } from './AuthContext';
import * as authApi from '@/api/authApi';
import { setAuthTokenGetter, setOnUnauthorized } from '@/api/client';

function decodeJwtPayload(token: string): { sub: string; exp: number } {
  const payload = token.split('.')[1];
  return JSON.parse(atob(payload));
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const accessTokenRef = useRef<string | null>(null);
  const refreshTokenRef = useRef<string | null>(null);
  const refreshTimerRef = useRef<ReturnType<typeof setInterval> | null>(null);

  const [user, setUser] = useState<string | null>(null);
  const [isAuthenticated, setIsAuthenticated] = useState(false);

  const navigate = useNavigate();

  const clearAuth = useCallback(() => {
    accessTokenRef.current = null;
    refreshTokenRef.current = null;
    setUser(null);
    setIsAuthenticated(false);
    if (refreshTimerRef.current) {
      clearInterval(refreshTimerRef.current);
      refreshTimerRef.current = null;
    }
  }, []);

  const logout = useCallback(() => {
    clearAuth();
    navigate('/login');
  }, [clearAuth, navigate]);

  const startRefreshTimer = useCallback(() => {
    // Clear any existing timer
    if (refreshTimerRef.current) {
      clearInterval(refreshTimerRef.current);
    }

    refreshTimerRef.current = setInterval(async () => {
      const token = accessTokenRef.current;
      const rt = refreshTokenRef.current;
      if (!token || !rt) return;

      try {
        const { exp } = decodeJwtPayload(token);
        const now = Math.floor(Date.now() / 1000);

        // Refresh if token expires within 60 seconds
        if (exp - now < 60) {
          const response = await authApi.refresh(rt);
          accessTokenRef.current = response.accessToken;
          refreshTokenRef.current = response.refreshToken;
        }
      } catch {
        // Refresh failed — session is over
        clearAuth();
        navigate('/login');
      }
    }, 30_000);
  }, [clearAuth, navigate]);

  const login = useCallback(async (email: string, password: string) => {
    const response = await authApi.login({ email, password });

    accessTokenRef.current = response.accessToken;
    refreshTokenRef.current = response.refreshToken;

    const { sub } = decodeJwtPayload(response.accessToken);
    setUser(sub);
    setIsAuthenticated(true);
    startRefreshTimer();
  }, [startRefreshTimer]);

  const register = useCallback(async (email: string, password: string) => {
    await authApi.register({ email, password });
  }, []);

  const getAccessToken = useCallback(() => {
    return accessTokenRef.current;
  }, []);

  // Wire up the API client to use our token getter and 401 handler
  useEffect(() => {
    setAuthTokenGetter(getAccessToken);
    setOnUnauthorized(logout);
  }, [getAccessToken, logout]);

  // Cleanup refresh timer on unmount
  useEffect(() => {
    return () => {
      if (refreshTimerRef.current) {
        clearInterval(refreshTimerRef.current);
      }
    };
  }, []);

  return (
    <AuthContext.Provider
      value={{ user, isAuthenticated, login, register, logout, getAccessToken }}
    >
      {children}
    </AuthContext.Provider>
  );
}
