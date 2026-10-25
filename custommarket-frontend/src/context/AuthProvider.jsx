import { useCallback, useEffect, useMemo, useState } from 'react';
import { AuthContext } from './AuthContext';
import { fetchCurrentUser, loginRequest, registerRequest } from '../services/auth';
import { clearStoredToken, getStoredToken, storeToken } from '../services/tokenStorage';

function toSessionUser(auth) {
  return {
    id: auth.userId ?? auth.id,
    name: auth.name,
    username: auth.username,
    email: auth.email,
    role: auth.role,
  };
}

function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [isInitializing, setIsInitializing] = useState(() => Boolean(getStoredToken()));

  useEffect(() => {
    if (!getStoredToken()) {
      return undefined;
    }

    let cancelled = false;

    fetchCurrentUser()
      .then((currentUser) => {
        if (!cancelled) {
          setUser(currentUser);
        }
      })
      .catch((error) => {
        if (cancelled) {
          return;
        }
        // A rejected token is discarded; a transient network failure keeps it so the next
        // refresh can retry instead of silently ending the session for good.
        if (error.response?.status === 401) {
          clearStoredToken();
        }
        setUser(null);
      })
      .finally(() => {
        if (!cancelled) {
          setIsInitializing(false);
        }
      });

    return () => {
      cancelled = true;
    };
  }, []);

  const login = useCallback(async ({ emailOrUsername, password }) => {
    const auth = await loginRequest({ emailOrUsername, password });
    storeToken(auth.token);
    const sessionUser = toSessionUser(auth);
    setUser(sessionUser);
    return sessionUser;
  }, []);

  const register = useCallback(
    async (payload) => {
      await registerRequest(payload);
      try {
        return await login({ emailOrUsername: payload.username, password: payload.password });
      } catch {
        throw new Error(
          'Your account was created, but signing in automatically failed. Please sign in with your new account.',
        );
      }
    },
    [login],
  );

  const logout = useCallback(() => {
    clearStoredToken();
    setUser(null);
  }, []);

  const refreshUser = useCallback(async () => {
    const currentUser = await fetchCurrentUser();
    setUser(toSessionUser(currentUser));
    return currentUser;
  }, []);

  const value = useMemo(
    () => ({
      user,
      isAuthenticated: Boolean(user),
      isInitializing,
      login,
      register,
      logout,
      refreshUser,
    }),
    [user, isInitializing, login, register, logout, refreshUser],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export default AuthProvider;
