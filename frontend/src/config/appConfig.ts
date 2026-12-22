const rawAppName = import.meta.env.VITE_APP_NAME?.trim();

function normalizeApiBaseUrl(raw?: string): string {
  const cleaned = (raw || 'http://localhost:8080/api').trim().replace(/\/+$/, '');
  if (!cleaned) return '/api';
  return cleaned.endsWith('/api') ? cleaned : `${cleaned}/api`;
}

export const appConfig = {
  appName: !rawAppName || rawAppName === 'NQT MASTER' ? 'Code_Here' : rawAppName,
  apiBaseUrl: normalizeApiBaseUrl(import.meta.env.VITE_API_BASE_URL),
} as const;
