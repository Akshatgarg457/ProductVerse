import api from './api';

export async function loginRequest({ emailOrUsername, password }) {
  const { data } = await api.post('/api/auth/login', { emailOrUsername, password });
  return data;
}

export async function registerRequest({ name, email, username, password }) {
  const { data } = await api.post('/api/auth/register', { name, email, username, password });
  return data;
}

export async function fetchCurrentUser() {
  const { data } = await api.get('/api/users/me');
  return data;
}
