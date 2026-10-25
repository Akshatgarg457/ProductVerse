import api from './api';

// ── Dashboard Summary ──────────────────────────────────────────────
// GET /api/admin/dashboard/summary  → AdminDashboardResponse
export async function fetchDashboardSummary({ signal } = {}) {
  const { data } = await api.get('/api/admin/dashboard/summary', { signal });
  return data;
}

// ── Analytics: Overview ────────────────────────────────────────────
// GET /api/admin/analytics/overview  → AnalyticsOverviewResponse
export async function fetchAnalyticsOverview({ signal } = {}) {
  const { data } = await api.get('/api/admin/analytics/overview', { signal });
  return data;
}

// ── Analytics: Community ───────────────────────────────────────────
// GET /api/admin/analytics/community  → CommunityAnalyticsResponse
export async function fetchCommunityAnalytics({ signal } = {}) {
  const { data } = await api.get('/api/admin/analytics/community', { signal });
  return data;
}

// ── Analytics: Marketplace ─────────────────────────────────────────
// GET /api/admin/analytics/marketplace  → MarketplaceAnalyticsResponse
export async function fetchMarketplaceAnalytics({ signal } = {}) {
  const { data } = await api.get('/api/admin/analytics/marketplace', { signal });
  return data;
}

// ── Users (paginated) ──────────────────────────────────────────────
// GET /api/admin/users?page=&size=  → Page<UserResponse>
export async function fetchAdminUsers({ page = 0, size = 10, signal } = {}) {
  const { data } = await api.get('/api/admin/users', { params: { page, size }, signal });
  return data;
}

// ── Orders ─────────────────────────────────────────────────────────
// GET /api/admin/orders?status=  → List<OrderResponse>
export async function fetchAdminOrders({ status, signal } = {}) {
  const params = {};
  if (status) params.status = status;
  const { data } = await api.get('/api/admin/orders', { params, signal });
  return data;
}

// GET /api/admin/orders/:orderId  → OrderResponse
export async function fetchAdminOrder(orderId, { signal } = {}) {
  const { data } = await api.get(`/api/admin/orders/${orderId}`, { signal });
  return data;
}

// PATCH /api/admin/orders/:orderId/status  → OrderResponse
export async function updateOrderStatus(orderId, status) {
  const { data } = await api.patch(`/api/admin/orders/${orderId}/status`, { status });
  return data;
}

// ── Products (admin CRUD) ──────────────────────────────────────────
// GET /api/products  → List<ProductResponse> (all active products, public)
export async function fetchAllProducts({ signal } = {}) {
  const { data } = await api.get('/api/products', { signal });
  return data;
}

// GET /api/products/:id  → ProductResponse
export async function fetchProduct(productId, { signal } = {}) {
  const { data } = await api.get(`/api/products/${productId}`, { signal });
  return data;
}

// POST /api/products  → ProductResponse  (admin)
export async function createProduct(product) {
  const { data } = await api.post('/api/products', product);
  return data;
}

// PUT /api/products/:id  → ProductResponse  (admin)
export async function updateProduct(productId, product) {
  const { data } = await api.put(`/api/products/${productId}`, product);
  return data;
}

// DELETE /api/products/:id  → 204  (admin, soft-deactivate)
export async function deactivateProduct(productId) {
  await api.delete(`/api/products/${productId}`);
}

// ── Product Variants ───────────────────────────────────────────────
// GET /api/products/:productId/variants → List<ProductVariantResponse>
export async function fetchProductVariants(productId, { signal } = {}) {
  const { data } = await api.get(`/api/products/${productId}/variants`, { signal });
  return data;
}

// POST /api/products/:productId/variants → ProductVariantResponse (admin)
export async function createProductVariant(productId, variant) {
  const { data } = await api.post(`/api/products/${productId}/variants`, variant);
  return data;
}

// PUT /api/products/:productId/variants/:variantId → ProductVariantResponse (admin)
export async function updateProductVariant(productId, variantId, variant) {
  const { data } = await api.put(`/api/products/${productId}/variants/${variantId}`, variant);
  return data;
}

// ── Categories (admin CRUD) ────────────────────────────────────────
// GET /api/categories  → List<CategoryResponse>
export async function fetchAllCategories({ signal } = {}) {
  const { data } = await api.get('/api/categories', { signal });
  return data;
}

// POST /api/categories  → CategoryResponse  (admin)
export async function createCategory(category) {
  const { data } = await api.post('/api/categories', category);
  return data;
}

// PUT /api/categories/:id  → CategoryResponse  (admin)
export async function updateCategory(categoryId, category) {
  const { data } = await api.put(`/api/categories/${categoryId}`, category);
  return data;
}

// DELETE /api/categories/:id  → 204  (admin, soft-deactivate)
export async function deactivateCategory(categoryId) {
  await api.delete(`/api/categories/${categoryId}`);
}
