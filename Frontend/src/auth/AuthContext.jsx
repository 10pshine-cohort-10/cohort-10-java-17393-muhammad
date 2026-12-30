import { createContext, useCallback, useContext, useMemo, useRef, useSyncExternalStore } from 'react';
import { ApiError, apiRequest, endSession, getToken, startSession, subscribe } from '../api/client.js';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  // The session itself lives in api/client.js; React just follows it
  const token = useSyncExternalStore(subscribe, getToken);
  const attemptRef = useRef(0);

  const logout = useCallback(() => {
    // Abandon any sign-in or registration that is still in flight
    attemptRef.current += 1;
    endSession();
  }, []);

  const authenticate = useCallback(async (path, body) => {
    const attempt = attemptRef.current + 1;
    attemptRef.current = attempt;

    const data = await apiRequest(path, { method: 'POST', body, auth: false });

    // A newer attempt (or a logout) happened while this one was waiting for the server
    if (attempt !== attemptRef.current) {
      throw new ApiError(0, 'This attempt was cancelled because a newer one started. Please try again.');
    }
    startSession(data.accessToken);
  }, []);

  const login = useCallback(
    (identifier, password) => authenticate('/api/auth/login', { identifier, password }),
    [authenticate]
  );

  const register = useCallback(
    ({ email, phone, password }) => authenticate('/api/auth/register', { email, phone, password }),
    [authenticate]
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