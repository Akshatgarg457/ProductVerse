export function getRedirectTarget(from, fallback = '/') {
  if (typeof from === 'string' && from.startsWith('/') && !from.startsWith('//')) {
    return from;
  }
  return fallback;
}
