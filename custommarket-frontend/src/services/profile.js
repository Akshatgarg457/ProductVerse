import api from './api';

export async function fetchProfile({ signal } = {}) {
  const { data } = await api.get('/api/users/me', { signal });
  return data;
}

export async function updateProfile({ name, username, profileImage }) {
  const { data } = await api.put('/api/users/me', { name, username, profileImage });
  return data;
}

export async function changePassword({ currentPassword, newPassword }) {
  await api.put('/api/users/me/password', { currentPassword, newPassword });
}
