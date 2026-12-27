import { apiRequest } from './client';

/**
 * Fetches all sneaker catalog products (public route, Redis cached).
 */
export function fetchProducts({ signal } = {}) {
  return apiRequest('/api/v1/products', { signal });
}

/**
 * Fetches a single product by SKU (public route, Redis cached).
 */
export function fetchProductBySku(sku, { signal } = {}) {
  return apiRequest(`/api/v1/products/${encodeURIComponent(sku)}`, { signal });
}

/**
 * Fetches a single product by database ID (public route, Redis cached).
 */
export function fetchProductById(id, { signal } = {}) {
  return apiRequest(`/api/v1/products/id/${encodeURIComponent(id)}`, { signal });
}

/**
 * Creates a new product release in inventory-service (requires ADMIN).
 */
export function createProduct({ name, brand, sku, price, stock, sizes, colors, imageUrl }) {
  return apiRequest('/api/v1/products', {
    method: 'POST',
    requiresAuth: true,
    body: {
      name,
      brand: brand || null,
      sku,
      price,
      stock,
      sizes: sizes || null,
      colors: colors || null,
      imageUrl: imageUrl || null,
    },
  });
}
