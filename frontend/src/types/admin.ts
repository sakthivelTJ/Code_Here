export interface CodingMonitorItem {
  submissionId: number;
  userEmail: string;
  problemTitle: string;
  language: string;
  verdict: string;
  passedCases: number;
  totalCases: number;
  submittedAt: string;
}

export interface AuditLogItem {
  id: number;
  actorEmail: string;
  action: string;
  targetEntity: string;
  targetId: string | null;
  details: string | null;
  createdAt: string;
}

export interface AdminDashboardData {
  totalUsers: number;
  activeUsers: number;
  totalExamAttempts: number;
  submittedAttempts: number;
  approvedQuestions: number;
  pendingQuestions: number;
  totalCodingSubmissions: number;
  acceptedCodingSubmissions: number;
  geminiRequestsToday: number;
  dailyGeminiLimit: number;
  recentCodingSubmissions: CodingMonitorItem[];
  recentAuditLogs: AuditLogItem[];
}

export interface AdminUserItem {
  id: number;
  fullName: string;
  email: string;
  role: 'ROLE_CANDIDATE' | 'ROLE_ADMIN';
  enabled: boolean;
  createdAt: string;
}

export interface SystemSettingsData {
  minQuestionsPerSectionDifficulty: number;
  dailyGeminiRequestLimit: number;
  backgroundGenerationEnabled: boolean;
  geminiRequestsToday: number;
  geminiConfigured: boolean;
  judge0Configured: boolean;
}
