import { ApiError, apiRequest } from './client';

/**
 * Fetches all payment records from payment-service (requires JWT).
 */
export function fetchPayments({ signal } = {}) {
  return apiRequest('/api/v1/payments', {
    requiresAuth: true,
    signal,
  });
}

/**
 * Fetches the payment record for a given orderId.
 * Returns null cleanly when 404 (e.g., inventory rejected before payment ran).
 */
export async function fetchPaymentByOrderId(orderId, { signal } = {}) {
  try {
    return await apiRequest(`/api/v1/payments/order/${encodeURIComponent(orderId)}`, {
      requiresAuth: true,
      signal,
    });
  } catch (err) {
    if (err instanceof ApiError && err.isNotFound) {
      return null;
    }
    throw err;
  }
}
