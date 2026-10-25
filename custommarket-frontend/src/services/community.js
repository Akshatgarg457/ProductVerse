import api from './api';

export async function fetchPublicDesigns({ signal } = {}) {
  const { data } = await api.get('/api/designs/public', { signal });
  return data;
}

export async function fetchDesignLikeCount(designId, { signal } = {}) {
  const { data } = await api.get(`/api/designs/${designId}/likes/count`, { signal });
  return data;
}

export async function likeDesign(designId) {
  const { data } = await api.post(`/api/designs/${designId}/likes`);
  return data;
}

export async function unlikeDesign(designId) {
  await api.delete(`/api/designs/${designId}/likes`);
}

export async function fetchDesignComments(designId, { signal } = {}) {
  const { data } = await api.get(`/api/designs/${designId}/comments`, { signal });
  return data;
}

export async function addDesignComment(designId, content) {
  const { data } = await api.post(`/api/designs/${designId}/comments`, { content });
  return data;
}

export async function updateDesignComment(commentId, content) {
  const { data } = await api.put(`/api/comments/${commentId}`, { content });
  return data;
}

export async function deleteDesignComment(commentId) {
  await api.delete(`/api/comments/${commentId}`);
}

export async function remixDesign(designId, name) {
  const payload = typeof name === 'string' && name.trim() ? { name: name.trim() } : {};
  const { data } = await api.post(`/api/designs/${designId}/remix`, payload);
  return data;
}
