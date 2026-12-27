const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080').replace(/\/+$/, '');
const AUTH_STORAGE_KEY = 'hypestream_auth_session';

export const AUTH_EXPIRED_EVENT = 'hypestream:auth-expired';

/**
 * Structured error representing gateway/microservice failures (401, 429 rate-limit, 503 fallback).
 */
export class ApiError extends Error {
  constructor({ status, message, code = 'API_ERROR', details = null }) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.code = code;
    this.details = details;
    this.isUnauthorized = status === 401;
    this.isForbidden = status === 403;
    this.isNotFound = status === 404;
    this.isRateLimited = status === 429;
    this.isFallback = status === 503 && code === 'FALLBACK';
  }
}

export function getStoredSession() {
  try {
    const raw = localStorage.getItem(AUTH_STORAGE_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export function saveStoredSession(session) {
  localStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(session));
}

export function clearStoredSession() {
  localStorage.removeItem(AUTH_STORAGE_KEY);
}

/**
 * Executes an HTTP request against the API Gateway with JWT auth, AbortSignal support,
 * and normalized handling for 401, 429 Rate Limiter, and 503 Resilience4j Fallbacks.
 */
export async function apiRequest(path, options = {}) {
  const {
    method = 'GET',
    body = null,
    requiresAuth = false,
    signal,
    headers: customHeaders = {},
  } = options;

  const headers = {
    Accept: 'application/json',
    ...customHeaders,
  };

  if (body !== null && !headers['Content-Type']) {
    headers['Content-Type'] = 'application/json';
  }

  const session = getStoredSession();
  if (session?.accessToken && (requiresAuth || !headers.Authorization)) {
    headers.Authorization = `Bearer ${session.accessToken}`;
  }

  let response;
  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      method,
      headers,
      body: body !== null ? JSON.stringify(body) : undefined,
      signal,
    });
  } catch (err) {
    if (err.name === 'AbortError') {
      throw err;
    }
    throw new ApiError({
      status: 0,
      code: 'NETWORK_ERROR',
      message: 'Unable to connect right now. Please check your connection and try again.',
    });
  }

  const contentType = response.headers.get('content-type') || '';
  const payload = contentType.includes('application/json')
    ? await response.json().catch(() => null)
    : await response.text().catch(() => null);

  if (response.ok) {
    return payload;
  }

  throw buildApiError(response.status, payload);
}

function buildApiError(status, payload) {
  if (status === 401) {
    clearStoredSession();
    window.dispatchEvent(new CustomEvent(AUTH_EXPIRED_EVENT));
    return new ApiError({
      status,
      code: 'UNAUTHORIZED',
      message: 'Your session expired or requires sign-in. Please log in to continue.',
    });
  }

  if (status === 403) {
    return new ApiError({
      status,
      code: 'FORBIDDEN',
      message: payload?.message || 'Admin privileges are required for this action.',
    });
  }

  if (status === 429) {
    return new ApiError({
      status,
      code: 'RATE_LIMITED',
      message: 'Too many requests in a short time. Please wait a few seconds and try again.',
    });
  }

  if (status === 503 && payload?.status === 'FALLBACK') {
    return new ApiError({
      status,
      code: 'FALLBACK',
      message: 'Our checkout service is momentarily busy. Please try again in a moment.',
      details: payload,
    });
  }

  const fallbackMsg =
    (typeof payload === 'object' && (payload?.message || payload?.error)) ||
    (typeof payload === 'string' && payload) ||
    `Request failed with status ${status}`;

  return new ApiError({
    status,
    code: payload?.status || 'API_ERROR',
    message: fallbackMsg,
    details: payload,
  });
}
