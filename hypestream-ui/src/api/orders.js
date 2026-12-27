import { apiRequest } from './client';

/**
 * Submits a drop order (POST /api/v1/orders) with chosen size, color, and quantity.
 */
export function createOrder({ productId, quantity, selectedSize, selectedColor }) {
  return apiRequest('/api/v1/orders', {
    method: 'POST',
    requiresAuth: true,
    body: {
      productId,
      quantity,
      selectedSize: selectedSize || null,
      selectedColor: selectedColor || null,
    },
  });
}

/**
 * Fetches all orders belonging to the authenticated user (scoped by Gateway X-User-Id).
 */
export function fetchOrders({ signal } = {}) {
  return apiRequest('/api/v1/orders', {
    requiresAuth: true,
    signal,
  });
}

/**
 * Fetches a single order by ID for live SAGA status polling.
 */
export function fetchOrderById(id, { signal } = {}) {
  return apiRequest(`/api/v1/orders/${encodeURIComponent(id)}`, {
    requiresAuth: true,
    signal,
  });
}
