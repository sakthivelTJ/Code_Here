import { DifficultyLevel, ExamSection, QuestionType, SourceType } from './question';
import { CodingProblem, CodingSubmission } from './coding';

export type ExamMode = 'REAL_EXAM' | 'PRACTICE';
export type DifficultyFilterMode = 'MIXED' | 'EASY' | 'MEDIUM' | 'HARD' | 'EXPERT' | 'CUSTOM';
export type AttemptStatus = 'GENERATED' | 'IN_PROGRESS' | 'SUBMITTED' | 'TIMED_OUT';
export type ProctorEventType =
  | 'TAB_SWITCH'
  | 'FOCUS_LOST'
  | 'FULLSCREEN_EXIT'
  | 'COPY_ATTEMPT'
  | 'PASTE_ATTEMPT';

export interface ExamSectionPack {
  id: number;
  sectionType: ExamSection;
  title: string;
  sectionOrder: number;
  questionCount: number;
  durationMinutes: number;
  marksPerQuestion: number;
  negativeMarksPerQuestion: number;
}

export interface ExamPack {
  id: number;
  code: string;
  title: string;
  description: string;
  examMode: ExamMode;
  totalDurationMinutes: number;
  practiceModel: boolean;
  sectionNavigationLocked: boolean;
  shuffleOptions: boolean;
  negativeMarkingEnabled: boolean;
  sections: ExamSectionPack[];
}

export interface GenerateExamPayload {
  examCode: string;
  examMode?: ExamMode;
  difficultyMode?: DifficultyFilterMode;
  easyPct?: number;
  mediumPct?: number;
  hardPct?: number;
  expertPct?: number;
  sectionDifficulties?: Partial<Record<ExamSection, DifficultyLevel>>;
  customSection?: ExamSection;
  topicFilter?: string;
  customQuestionCount?: number;
  seed?: number;
}

export interface ShuffledOption {
  optionId: number;
  label: string;
  text: string;
}

export interface ExamQuestionView {
  examQuestionId: number;
  questionId: number;
  sectionType: ExamSection;
  topic: string;
  subtopic: string;
  difficulty: DifficultyLevel;
  questionType: QuestionType;
  sourceType: SourceType;
  sourceLabel: string;
  questionOrder: number;
  questionText: string;
  expectedTimeSeconds: number;
  marks: number;
  negativeMarks: number;
  options: ShuffledOption[];
  codingProblem?: CodingProblem | null;
  latestCodingSubmission?: CodingSubmission | null;
}

export interface ExamAttemptSummary {
  attemptId: number;
  examCode: string;
  examTitle: string;
  examMode: ExamMode;
  difficultyMode: DifficultyFilterMode;
  easyPct: number;
  mediumPct: number;
  hardPct: number;
  expertPct: number;
  randomSeed: number;
  status: AttemptStatus;
  totalQuestions: number;
  totalMarks: number;
  score: number;
  accuracyPct: number;
  createdAt: string;
}

export interface GeneratedExam {
  attempt: ExamAttemptSummary;
  totalDurationMinutes: number;
  sectionNavigationLocked: boolean;
  difficultyBreakdown: Record<string, number>;
  sectionBreakdown: Record<string, number>;
  poolNotices: string[];
  questions: ExamQuestionView[];
}

export interface SessionSection {
  sectionId: number;
  sectionType: ExamSection;
  title: string;
  sectionOrder: number;
  durationMinutes: number;
}

export interface SessionQuestion {
  examQuestionId: number;
  questionId: number;
  sectionOrder: number;
  sectionType: ExamSection;
  topic: string;
  subtopic: string;
  difficulty: string;
  questionType: string;
  sourceLabel: string;
  questionOrder: number;
  questionText: string;
  expectedTimeSeconds: number;
  marks: number;
  negativeMarks: number;
  options: ShuffledOption[];
  codingProblem?: CodingProblem | null;
  latestCodingSubmission?: CodingSubmission | null;
}

export interface SavedResponseItem {
  examQuestionId: number;
  selectedOptionId: number | null;
  markedForReview: boolean;
  visited: boolean;
  timeSpentSeconds: number;
}

export interface ExamSession {
  attemptId: number;
  examCode: string;
  examTitle: string;
  examMode: ExamMode;
  status: AttemptStatus;
  sectionNavigationLocked: boolean;
  activeSectionOrder: number;
  totalDurationMinutes: number;
  startedAt: string;
  expiresAt: string | null;
  serverNow: string;
  remainingSeconds: number | null;
  tabSwitchCount: number;
  focusLossCount: number;
  sections: SessionSection[];
  questions: SessionQuestion[];
  savedResponses: SavedResponseItem[];
}

export interface PracticeFeedback {
  correct: boolean;
  correctOptionId: number;
  explanation: string | null;
  solutionSteps: string | null;
  formulaHint: string | null;
}

export interface SaveResponseResult {
  examQuestionId: number;
  selectedOptionId: number | null;
  markedForReview: boolean;
  visited: boolean;
  timeSpentSeconds: number;
  savedAt: string;
  timedOut: boolean;
  practiceFeedback: PracticeFeedback | null;
}

export interface ResultBreakdownItem {
  name: string;
  total: number;
  correct: number;
  wrong: number;
  skipped: number;
  score: number;
  maxScore: number;
  accuracyPct: number;
}

export interface ProctorEventItem {
  eventType: ProctorEventType;
  details: string | null;
  occurredAt: string;
}

export interface QuestionReviewItem {
  examQuestionId: number;
  questionId: number;
  questionOrder: number;
  sectionType: ExamSection;
  topic: string;
  difficulty: DifficultyLevel;
  sourceLabel: string;
  questionText: string;
  options: ShuffledOption[];
  selectedOptionId: number | null;
  correctOptionId: number | null;
  correct: boolean;
  skipped: boolean;
  marksAwarded: number;
  maxMarks: number;
  timeSpentSeconds: number;
  explanation: string | null;
  solutionSteps: string | null;
  formulaHint: string | null;
}

export interface ExamResult {
  attemptId: number;
  examCode: string;
  examTitle: string;
  examMode: ExamMode;
  status: AttemptStatus;
  randomSeed: number;
  startedAt: string | null;
  submittedAt: string | null;
  durationUsedSeconds: number;
  totalQuestions: number;
  attemptedCount: number;
  correctCount: number;
  wrongCount: number;
  skippedCount: number;
  totalMarks: number;
  score: number;
  accuracyPct: number;
  tabSwitchCount: number;
  focusLossCount: number;
  sectionBreakdown: ResultBreakdownItem[];
  topicBreakdown: ResultBreakdownItem[];
  difficultyBreakdown: ResultBreakdownItem[];
  proctorEvents: ProctorEventItem[];
  questionReviews: QuestionReviewItem[];
}
