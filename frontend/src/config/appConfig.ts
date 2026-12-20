const rawAppName = import.meta.env.VITE_APP_NAME?.trim();

export const appConfig = {
  appName: !rawAppName || rawAppName === 'NQT MASTER' ? 'Code_Here' : rawAppName,
  apiBaseUrl: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api',
} as const;
