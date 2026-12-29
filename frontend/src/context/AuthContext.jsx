import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { api, getStoredToken, setStoredToken } from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [token, setToken] = useState(() => getStoredToken());
  const [loading, setLoading] = useState(() => Boolean(getStoredToken()));

  const clearSession = useCallback(() => {
    setStoredToken(null);
    setToken(null);
    setUser(null);
  }, []);

  const applySession = useCallback((authResponse) => {
    setStoredToken(authResponse.token);
    setToken(authResponse.token);
    setUser(authResponse.user);
    return authResponse.user;
  }, []);

  useEffect(() => {
    let active = true;

    async function hydrate() {
      const stored = getStoredToken();
      if (!stored) {
        if (active) setLoading(false);
        return;
      }

      try {
        const currentUser = await api.me();
        if (active) setUser(currentUser);
      } catch {
        if (active) clearSession();
      } finally {
        if (active) setLoading(false);
      }
    }

    hydrate();
    return () => {
      active = false;
    };
  }, [clearSession]);

  const register = useCallback(
    async (fullName, email, password) => {
      const data = await api.register({ fullName, email, password });
      return applySession(data);
    },
    [applySession]
  );

  const login = useCallback(
    async (email, password) => {
      const data = await api.login({ email, password });
      return applySession(data);
    },
    [applySession]
  );

  const value = useMemo(
    () => ({
      user,
      token,
      loading,
      isAuthenticated: Boolean(user),
      isAdmin: user?.role === 'ADMIN',
      register,
      login,
      logout: clearSession,
    }),
    [user, token, loading, register, login, clearSession]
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
