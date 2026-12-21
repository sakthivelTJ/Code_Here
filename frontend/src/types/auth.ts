export interface UserProfileData {
  id: number;
  fullName: string;
  email: string;
  role: string;
  targetRole: string;
  college: string | null;
  graduationYear: number | null;
  preferredLanguage: string;
  createdAt: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresInSeconds: number;
  user: UserProfileData;
}

export interface RegisterPayload {
  fullName: string;
  email: string;
  password: string;
  college?: string;
  graduationYear?: number;
}

export interface LoginPayload {
  email: string;
  password: string;
}

export interface UpdateProfilePayload {
  fullName?: string;
  targetRole?: string;
  college?: string;
  graduationYear?: number;
  preferredLanguage?: string;
}

export interface ApiErrorPayload {
  timestamp?: string;
  status?: number;
  error?: string;
  message: string;
  path?: string;
  fieldErrors?: Record<string, string>;
}

export interface HealthStatus {
  service: string;
  phase: string;
  status: 'UP' | 'DEGRADED';
  database: 'CONNECTED' | 'DISCONNECTED';
  timestamp: string;
  integrations: {
    gemini: { enabled: boolean; configured: boolean; phase: string };
    openai?: { enabled: boolean; configured: boolean };
    judge0: { enabled: boolean; configured: boolean; phase: string };
    onlineCompiler?: { enabled: boolean; configured: boolean };
  };
}
