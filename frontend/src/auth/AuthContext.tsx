import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react';
import { api } from '../api';
import {
  clearTokens,
  getRefreshToken,
  hasStoredSession,
  refreshSession,
  setSessionLostHandler,
  storeTokens,
} from '../api/client';
import type { User } from '../api/types';

type Status = 'loading' | 'authed' | 'anon';

interface AuthContextValue {
  status: Status;
  user: User | null;
  login: (email: string, password: string) => Promise<void>;
  register: (email: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [status, setStatus] = useState<Status>('loading');
  const [user, setUser] = useState<User | null>(null);

  // Restore the session on page load using the stored refresh token.
  useEffect(() => {
    setSessionLostHandler(() => {
      setUser(null);
      setStatus('anon');
    });
    let cancelled = false;
    (async () => {
      if (!hasStoredSession()) {
        setStatus('anon');
        return;
      }
      try {
        if (await refreshSession()) {
          const me = await api.me();
          if (!cancelled) {
            setUser(me);
            setStatus('authed');
          }
        } else if (!cancelled) {
          setStatus('anon');
        }
      } catch {
        if (!cancelled) setStatus('anon');
      }
    })();
    return () => {
      cancelled = true;
    };
  }, []);

  const login = useCallback(async (email: string, password: string) => {
    const tokens = await api.login(email, password);
    storeTokens(tokens);
    setUser(await api.me());
    setStatus('authed');
  }, []);

  const register = useCallback(
    async (email: string, password: string) => {
      await api.register(email, password);
      await login(email, password);
    },
    [login],
  );

  const logout = useCallback(async () => {
    const token = getRefreshToken();
    if (token) {
      try {
        await api.logout(token);
      } catch {
        /* the token is cleared locally either way */
      }
    }
    clearTokens();
    setUser(null);
    setStatus('anon');
  }, []);

  const value = useMemo(
    () => ({ status, user, login, register, logout }),
    [status, user, login, register, logout],
  );
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
