import { apiRequest } from './client';

/**
 * Registers a standard USER account via auth-service and returns an AuthResponse with JWT.
 */
export function registerUser({ name, email, password }, options = {}) {
  return apiRequest('/api/v1/auth/register', {
    method: 'POST',
    body: { name, email, password },
    signal: options.signal,
  });
}

/**
 * Authenticates an existing user or admin via auth-service and returns an AuthResponse with JWT.
 */
export function loginUser({ email, password }, options = {}) {
  return apiRequest('/api/v1/auth/login', {
    method: 'POST',
    body: { email, password },
    signal: options.signal,
  });
}
