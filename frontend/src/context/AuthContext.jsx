import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { api, BACKEND_URL } from '../api/client';

const AuthContext = createContext(null);

/** Holds the logged-in Google user and role (ADMIN / USER) for the whole app. */
export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);

  const refresh = useCallback(async () => {
    try {
      const me = await api.me();
      setUser(me.authenticated ? me : null);
    } catch {
      setUser(null);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { refresh(); }, [refresh]);

  const login = () => { window.location.href = `${BACKEND_URL}/oauth2/authorization/google`; };

  const logout = async () => {
    try { await api.logout(); } finally { setUser(null); window.location.href = '/login'; }
  };

  return (
    <AuthContext.Provider value={{ user, loading, isAdmin: user?.role === 'ADMIN', login, logout, refresh }}>
      {children}
    </AuthContext.Provider>
  );
}

export const useAuth = () => useContext(AuthContext);
