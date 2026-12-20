export type ExamSection =
  | 'NUMERICAL'
  | 'VERBAL'
  | 'REASONING'
  | 'ADVANCED_APTITUDE'
  | 'CODING';

export type DifficultyLevel = 'EASY' | 'MEDIUM' | 'HARD' | 'EXPERT';

export type QuestionType = 'MCQ' | 'NUMERIC_INPUT' | 'CODING';

export type QuestionStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'ARCHIVED';

export type SourceType =
  | 'ADMIN_ADDED'
  | 'CODE_GENERATED'
  | 'AI_GENERATED'
  | 'OFFICIAL_SAMPLE'
  | 'REPORTED_PATTERN'
  | 'PATTERN_INSPIRED';

export interface QuestionOption {
  id: number;
  optionLabel: string;
  optionText: string;
  correct: boolean | null;
  displayOrder: number;
}

export interface QuestionItem {
  id: number;
  section: ExamSection;
  categoryId: number;
  topic: string;
  subtopic: string;
  difficulty: DifficultyLevel;
  questionType: QuestionType;
  sourceType: SourceType;
  sourceLabel: string;
  status: QuestionStatus;
  questionText: string;
  explanation: string | null;
  solutionSteps: string | null;
  formulaHint: string | null;
  expectedTimeSeconds: number;
  marks: number;
  negativeMarks: number;
  usageCount: number;
  attemptCount: number;
  correctCount: number;
  qualityScore: number;
  options: QuestionOption[];
  createdAt: string;
  updatedAt: string;
}

export interface CategoryItem {
  id: number;
  section: ExamSection;
  topic: string;
  subtopic: string;
  description: string | null;
}

export interface QuestionBankStats {
  totalApproved: number;
  totalPending: number;
  totalRejected: number;
  totalArchived: number;
  approvedBySection: Record<string, number>;
  approvedByDifficulty: Record<string, number>;
}

export interface BulkImportResult {
  totalReceived: number;
  importedCount: number;
  skippedDuplicateCount: number;
  failedCount: number;
  errors: string[];
}

export interface CreateQuestionPayload {
  section: ExamSection;
  topic: string;
  subtopic?: string;
  difficulty: DifficultyLevel;
  questionType?: QuestionType;
  sourceType?: SourceType;
  status?: QuestionStatus;
  questionText: string;
  explanation?: string;
  solutionSteps?: string;
  formulaHint?: string;
  expectedTimeSeconds?: number;
  marks?: number;
  negativeMarks?: number;
  options: Array<{ optionText: string; correct: boolean }>;
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}
