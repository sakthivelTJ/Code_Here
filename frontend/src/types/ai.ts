import { DifficultyLevel, ExamSection, SourceType } from './question';

export type GenerationLogStatus = 'COMPLETED' | 'SKIPPED_OFFLINE' | 'QUOTA_EXCEEDED' | 'FAILED';

export interface GenerationLog {
  id: number;
  providerName: string;
  section: ExamSection;
  topic: string;
  difficulty: DifficultyLevel;
  sourceType: SourceType;
  requestedCount: number;
  generatedCount: number;
  approvedCount: number;
  rejectedCount: number;
  apiCallsUsed: number;
  status: GenerationLogStatus;
  errorMessage: string | null;
  createdAt: string;
}

export interface GenerationStatus {
  geminiEnabled: boolean;
  geminiConfigured: boolean;
  providerName: string;
  backgroundGenerationEnabled: boolean;
  minQuestionsThreshold: number;
  dailyRequestLimit: number;
  requestsUsedToday: number;
  totalValidationsPassed: number;
  totalValidationsRejected: number;
  recentLogs: GenerationLog[];
}

export interface ValidationResultItem {
  id: number;
  questionId: number | null;
  questionTextPreview: string;
  passed: boolean;
  schemaValid: boolean;
  fieldsComplete: boolean;
  uniqueOptions: boolean;
  notDuplicate: boolean;
  syllabusRelevant: boolean;
  difficultyValid: boolean;
  ambiguityCheckPassed: boolean;
  independentSolverMatched: boolean;
  deterministicVerified: boolean;
  rejectionReason: string | null;
  validatedAt: string;
}

export interface PatternProfile {
  section: ExamSection;
  commonTopics: string[];
  repeatedStructures: string[];
  solvingTechniques: string[];
  difficultyFocus: string;
  disclaimer: string;
}
