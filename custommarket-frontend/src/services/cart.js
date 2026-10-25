import api from './api';

export async function fetchCart({ signal } = {}) {
  const { data } = await api.get('/api/cart', { signal });
  return data;
}

export async function addCartItem({ variantId, quantity, designId }) {
  const payload = { variantId, quantity };
  if (designId != null) {
    payload.designId = designId;
  }
  const { data } = await api.post('/api/cart/items', payload);
  return data;
}

export async function updateCartItem(itemId, quantity) {
  const { data } = await api.put(`/api/cart/items/${itemId}`, { quantity });
  return data;
}

export async function removeCartItem(itemId) {
  await api.delete(`/api/cart/items/${itemId}`);
}

export async function clearCart() {
  await api.delete('/api/cart');
}
