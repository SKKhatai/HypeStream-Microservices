import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { loginUser, registerUser } from '../api/auth';
import {
  AUTH_EXPIRED_EVENT,
  clearStoredSession,
  getStoredSession,
  saveStoredSession,
} from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [session, setSession] = useState(() => getStoredSession());
  const [sessionNotice, setSessionNotice] = useState(null);
  const queryClient = useQueryClient();

  const logout = useCallback(() => {
    clearStoredSession();
    setSession(null);
    queryClient.removeQueries({ queryKey: ['orders'] });
    queryClient.removeQueries({ queryKey: ['payments'] });
    queryClient.removeQueries({ queryKey: ['payment'] });
  }, [queryClient]);

  useEffect(() => {
    const handleExpired = () => {
      clearStoredSession();
      setSession(null);
      setSessionNotice('Your session expired. Please sign in again.');
      queryClient.removeQueries({ queryKey: ['orders'] });
      queryClient.removeQueries({ queryKey: ['payments'] });
    };
    window.addEventListener(AUTH_EXPIRED_EVENT, handleExpired);
    return () => window.removeEventListener(AUTH_EXPIRED_EVENT, handleExpired);
  }, [queryClient]);

  const persistSession = useCallback((authResponse) => {
    saveStoredSession(authResponse);
    setSession(authResponse);
    setSessionNotice(null);
  }, []);

  const loginMutation = useMutation({
    mutationFn: loginUser,
    onSuccess: persistSession,
  });

  const registerMutation = useMutation({
    mutationFn: registerUser,
    onSuccess: persistSession,
  });

  const value = {
    user: session,
    isAuthenticated: Boolean(session?.accessToken),
    isAdmin: session?.role === 'ADMIN',
    sessionNotice,
    clearSessionNotice: () => setSessionNotice(null),
    login: loginMutation.mutateAsync,
    register: registerMutation.mutateAsync,
    isLoggingIn: loginMutation.isPending,
    isRegistering: registerMutation.isPending,
    logout,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used inside AuthProvider');
  }
  return ctx;
}
