import api from './api';

// POST /api/ai-image/generate — prompt plus optional print context.
// Response: { imageUrl, available, format, hasAlpha, transparentRequested, reason, retryAfterSeconds }
export async function generateAiImage({
  prompt,
  width,
  height,
  style,
  productName,
  placement,
  composition,
  background,
  signal,
} = {}) {
  const { data } = await api.post(
    '/api/ai-image/generate',
    { prompt, width, height, style, productName, placement, composition, background },
    { signal, timeout: 100000 },
  );
  return data;
}
