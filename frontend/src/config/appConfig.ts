export const appConfig = {
  appName: import.meta.env.VITE_APP_NAME || 'NQT MASTER',
  apiBaseUrl: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api',
} as const;
