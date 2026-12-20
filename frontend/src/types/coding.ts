import { DifficultyLevel } from './question';

export type CodingLanguage = 'JAVA_11' | 'JAVA_17' | 'JAVA_21' | 'PYTHON_3' | 'CPP';
export type SubmissionMode = 'RUN' | 'SUBMIT';
export type CodingVerdict =
  | 'ACCEPTED'
  | 'PARTIAL'
  | 'WRONG_ANSWER'
  | 'COMPILATION_ERROR'
  | 'RUNTIME_ERROR'
  | 'TIME_LIMIT_EXCEEDED'
  | 'SANDBOX_UNAVAILABLE';

export interface SampleTestCase {
  id: number;
  displayOrder: number;
  inputData: string;
  expectedOutput: string;
}

export interface CodingProblem {
  id: number;
  questionId: number;
  slug: string;
  title: string;
  topic: string;
  difficulty: DifficultyLevel;
  statement: string;
  inputFormat: string;
  outputFormat: string;
  constraints: string;
  sampleExplanation: string | null;
  timeLimitMs: number;
  memoryLimitKb: number;
  partialScoringEnabled: boolean;
  maxMarks: number;
  starterCodeJava: string;
  starterCodePython: string;
  starterCodeCpp: string;
  expectedComplexity: string | null;
  sampleTestCases: SampleTestCase[];
}

export interface TestCaseOutcome {
  caseNumber: number;
  sample: boolean;
  passed: boolean;
  statusLabel: string;
  runtimeMs: number | null;
  memoryKb: number | null;
  inputData: string | null;
  expectedOutput: string | null;
  actualOutput: string | null;
  errorMessage: string | null;
}

export interface CodingSubmission {
  submissionId: number;
  problemId: number;
  problemTitle: string;
  attemptId: number | null;
  language: CodingLanguage;
  submissionMode: SubmissionMode;
  verdict: CodingVerdict;
  passedCases: number;
  totalCases: number;
  scoreAwarded: number;
  maxScore: number;
  maxRuntimeMs: number | null;
  maxMemoryKb: number | null;
  compileOutput: string | null;
  feedbackSummary: string | null;
  submittedAt: string;
  testResults: TestCaseOutcome[];
}
