import api from './api';

export async function fetchMarketplaceProducts({ categoryId, search, sort, signal } = {}) {
  const params = {};
  if (categoryId) params.categoryId = categoryId;
  if (search) params.search = search;
  if (sort) params.sort = sort;

  const { data } = await api.get('/api/marketplace/products', { params, signal });
  return data;
}

export async function fetchActiveCategories({ signal } = {}) {
  const { data } = await api.get('/api/categories/active', { signal });
  return data;
}

export async function fetchMarketplaceProduct(productId, { signal } = {}) {
  const { data } = await api.get(`/api/marketplace/products/${productId}`, { signal });
  return data;
}

export async function fetchMarketplaceVariants(productId, { signal } = {}) {
  const { data } = await api.get(`/api/marketplace/products/${productId}/variants`, { signal });
  return data;
}
