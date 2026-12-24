import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import {
  apiRequest,
  clearToken,
  getStoredToken,
  setUnauthorizedHandler,
  storeToken,
} from '../api/client.js';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => getStoredToken());

  const startSession = useCallback((newToken) => {
    storeToken(newToken);
    setToken(newToken);
  }, []);

  const logout = useCallback(() => {
    clearToken();
    setToken(null);
  }, []);

  // If the server rejects our token (for example it expired), end the session
  useEffect(() => {
    setUnauthorizedHandler(logout);
    return () => setUnauthorizedHandler(null);
  }, [logout]);

  const login = useCallback(
    async (identifier, password) => {
      const data = await apiRequest('/api/auth/login', {
        method: 'POST',
        body: { identifier, password },
        auth: false,
      });
      startSession(data.accessToken);
    },
    [startSession]
  );

  const register = useCallback(
    async ({ email, phone, password }) => {
      const data = await apiRequest('/api/auth/register', {
        method: 'POST',
        body: { email, phone, password },
        auth: false,
      });
      startSession(data.accessToken);
    },
    [startSession]
  );

  const value = useMemo(
    () => ({ isAuthenticated: Boolean(token), login, register, logout }),
    [token, login, register, logout]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used inside an AuthProvider');
  }
  return context;
}