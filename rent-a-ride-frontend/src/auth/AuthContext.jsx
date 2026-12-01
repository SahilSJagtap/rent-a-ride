import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { clearSession, loadSession, onUnauthorized, saveSession } from '../api/client';
import { userApi } from '../api/endpoints';

const AuthContext = createContext(null);

export function primaryRole(user) {
  const roles = user?.roles || [];
  if (roles.includes('ADMIN')) return 'ADMIN';
  if (roles.includes('VENDOR')) return 'VENDOR';
  if (roles.includes('CUSTOMER')) return 'CUSTOMER';
  return null;
}

export function homePathFor(role) {
  if (role === 'ADMIN') return '/admin';
  if (role === 'VENDOR') return '/vendor';
  if (role === 'CUSTOMER') return '/account/bookings';
  return '/';
}

function initialSession() {
  const s = loadSession();
  if (!s?.token) return null;
  if (s.expiresAt && s.expiresAt < Date.now()) {
    clearSession();
    return null;
  }
  return s;
}

export function AuthProvider({ children }) {
  const [session, setSession] = useState(initialSession);
  const [expired, setExpired] = useState(false);

  const signOut = useCallback(() => {
    clearSession();
    setSession(null);
  }, []);

  const signIn = useCallback((authResponse) => {
    const next = {
      token: authResponse.token,
      expiresAt: Date.now() + (authResponse.expiresInMs || 0),
      user: authResponse.user,
    };
    saveSession(next);
    setSession(next);
    setExpired(false);
  }, []);

  const updateUser = useCallback((user) => {
    setSession((prev) => {
      if (!prev) return prev;
      const next = { ...prev, user };
      saveSession(next);
      return next;
    });
  }, []);

  // Any 401 from a protected call means the token is invalid or expired.
  useEffect(() => {
    onUnauthorized(() => {
      clearSession();
      setSession(null);
      setExpired(true);
    });
    return () => onUnauthorized(null);
  }, []);

  // Sign out automatically when the token's lifetime ends.
  useEffect(() => {
    if (!session?.expiresAt) return undefined;
    const ms = session.expiresAt - Date.now();
    if (ms <= 0) {
      signOut();
      setExpired(true);
      return undefined;
    }
    const id = setTimeout(() => {
      signOut();
      setExpired(true);
    }, Math.min(ms, 2147483000));
    return () => clearTimeout(id);
  }, [session?.expiresAt, signOut]);

  // Refresh the user once on load so role / status changes made by an admin show up.
  const token = session?.token;
  useEffect(() => {
    if (!token) return;
    userApi
      .me()
      .then((user) => updateUser(user))
      .catch(() => {});
  }, [token, updateUser]);

  const value = useMemo(
    () => ({
      user: session?.user || null,
      token: session?.token || null,
      role: primaryRole(session?.user),
      isAuthenticated: Boolean(session?.token),
      expired,
      clearExpired: () => setExpired(false),
      signIn,
      signOut,
      updateUser,
    }),
    [session, expired, signIn, signOut, updateUser]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside <AuthProvider>');
  return ctx;
}
