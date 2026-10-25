import api from './api';

// POST /api/chatbot/message — { message ≤1000 } → { reply, available }
export async function sendChatMessage(message, { signal } = {}) {
  const { data } = await api.post('/api/chatbot/message', { message }, { signal });
  return data;
}
