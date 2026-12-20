import { apiClient } from './apiClient';
import {
  ExamAttemptSummary,
  ExamPack,
  ExamResult,
  ExamSession,
  GeneratedExam,
  GenerateExamPayload,
  ProctorEventType,
  SaveResponseResult,
} from '../types/exam';

export const examService = {
  async listPacks(): Promise<ExamPack[]> {
    const { data } = await apiClient.get<ExamPack[]>('/exams');
    return data;
  },

  async generateExam(payload: GenerateExamPayload): Promise<GeneratedExam> {
    const { data } = await apiClient.post<GeneratedExam>('/exams/generate', payload);
    return data;
  },

  async getAttemptQuestions(attemptId: number): Promise<GeneratedExam> {
    const { data } = await apiClient.get<GeneratedExam>(`/exams/${attemptId}/questions`);
    return data;
  },

  async listAttempts(): Promise<ExamAttemptSummary[]> {
    const { data } = await apiClient.get<ExamAttemptSummary[]>('/exams/attempts');
    return data;
  },

  async startOrResume(attemptId: number): Promise<ExamSession> {
    const { data } = await apiClient.post<ExamSession>(`/exams/${attemptId}/start`);
    return data;
  },

  async saveResponse(
    attemptId: number,
    payload: {
      examQuestionId: number;
      selectedOptionId: number | null;
      markedForReview?: boolean;
      visited?: boolean;
      timeSpentSeconds?: number;
      checkAnswer?: boolean;
    }
  ): Promise<SaveResponseResult> {
    const { data } = await apiClient.post<SaveResponseResult>(
      `/exams/${attemptId}/responses`,
      payload
    );
    return data;
  },

  async advanceSection(attemptId: number): Promise<ExamSession> {
    const { data } = await apiClient.post<ExamSession>(`/exams/${attemptId}/advance-section`);
    return data;
  },

  async logProctorEvent(
    attemptId: number,
    eventType: ProctorEventType,
    details?: string
  ): Promise<void> {
    await apiClient.post(`/exams/${attemptId}/proctor-events`, { eventType, details });
  },

  async submitExam(attemptId: number): Promise<ExamResult> {
    const { data } = await apiClient.post<ExamResult>(`/exams/${attemptId}/submit`);
    return data;
  },

  async getResults(attemptId: number): Promise<ExamResult> {
    const { data } = await apiClient.get<ExamResult>(`/exams/${attemptId}/results`);
    return data;
  },
};
