import { DifficultyLevel, ExamSection } from './question';

export type MasteryLevel = 'BEGINNER' | 'DEVELOPING' | 'PROFICIENT' | 'MASTER';

export interface TrendPoint {
  attemptId: number;
  label: string;
  examTitle: string;
  scorePct: number;
  accuracyPct: number;
  avgTimeSeconds: number;
  date: string;
}

export interface SectionMetric {
  section: string;
  attempts: number;
  accuracyPct: number;
  avgTimeSeconds: number;
}

export interface DifficultyMetric {
  difficulty: string;
  total: number;
  correct: number;
  accuracyPct: number;
}

export interface TopicMasteryItem {
  section: ExamSection;
  topic: string;
  attemptsCount: number;
  correctCount: number;
  accuracyPct: number;
  avgTimeSeconds: number;
  masteryLevel: MasteryLevel;
}

export interface AnalyticsDashboard {
  totalMockAttempts: number;
  highestScorePct: number;
  averageScorePct: number;
  overallAccuracyPct: number;
  totalQuestionsAttempted: number;
  totalQuestionsSkipped: number;
  averageSolvingTimeSeconds: number;
  codingSuccessRatePct: number;
  codingSubmissionsCount: number;
  codingAcceptedCount: number;
  performanceTrend: TrendPoint[];
  sectionPerformance: SectionMetric[];
  difficultyPerformance: DifficultyMetric[];
  topicMastery: TopicMasteryItem[];
  strongTopics: TopicMasteryItem[];
  weakTopics: TopicMasteryItem[];
  recommendedNextMockCode: string;
  recommendedNextMockReason: string;
  disclaimer: string;
}

export interface WeaknessItem {
  caseCode: string;
  severity: 'HIGH' | 'MEDIUM' | 'LOW';
  title: string;
  evidence: string;
  recommendation: string;
  suggestedExamCode: string;
  suggestedTopic: string | null;
  suggestedDifficulty: string;
}

export interface RoadmapStep {
  priority: number;
  focusArea: string;
  action: string;
  targetMetric: string;
}

export interface WeaknessReport {
  detectedWeaknesses: WeaknessItem[];
  prioritizedRoadmap: RoadmapStep[];
}

export interface AdaptiveProfile {
  section: ExamSection;
  adaptiveEnabled: boolean;
  currentDifficulty: DifficultyLevel;
  lastAccuracyPct: number;
  avgSolvingSeconds: number;
  consecutiveHighAccuracy: number;
  consecutiveLowAccuracy: number;
  recommendationNote: string | null;
}

export interface RecommendationsData {
  adaptiveProfiles: AdaptiveProfile[];
  topActions: WeaknessItem[];
  nextMockSummary: string;
}
