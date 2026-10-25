import api from './api';

export async function fetchMyDesigns({ signal } = {}) {
  const { data } = await api.get('/api/designs/my', { signal });
  return data;
}

export async function fetchMyDesign(designId, { signal } = {}) {
  const { data } = await api.get(`/api/designs/my/${designId}`, { signal });
  return data;
}

export async function createDesign(payload) {
  const { data } = await api.post('/api/designs', payload);
  return data;
}

// Alias for backward compatibility
export const saveDesign = createDesign;

export async function updateDesign(designId, payload) {
  const { data } = await api.put(`/api/designs/${designId}`, payload);
  return data;
}

export async function publishDesign(designId) {
  const { data } = await api.patch(`/api/designs/${designId}/publish`);
  return data;
}

export async function makeDesignPrivate(designId) {
  const { data } = await api.patch(`/api/designs/${designId}/private`);
  return data;
}
