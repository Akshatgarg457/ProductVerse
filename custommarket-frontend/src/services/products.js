import api from './api';

/**
 * Fetch all active products
 * GET /api/products
 */
export async function fetchProducts({ limit = 100, signal } = {}) {
  const { data } = await api.get('/api/products', { params: { limit }, signal });
  return data;
}

/**
 * Fetch a single product by ID
 * GET /api/products/:id
 */
export async function fetchProduct(productId, { signal } = {}) {
  const { data } = await api.get(`/api/products/${productId}`, { signal });
  return data;
}
