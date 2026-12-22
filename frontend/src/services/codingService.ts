import { apiClient } from './apiClient';
import { CodingLanguage, CodingProblem, CodingSubmission } from '../types/coding';
import { DifficultyLevel } from '../types/question';

export const codingService = {
  async getSandboxStatus(): Promise<{ sandboxReady: boolean }> {
    const { data } = await apiClient.get<{ sandboxReady: boolean }>('/coding/status');
    return data;
  },

  async listProblems(): Promise<CodingProblem[]> {
    const { data } = await apiClient.get<CodingProblem[]>('/coding/problems');
    return data;
  },

  async getProblem(problemId: number): Promise<CodingProblem> {
    const { data } = await apiClient.get<CodingProblem>(`/coding/problems/${problemId}`);
    return data;
  },

  async runSamples(payload: {
    problemId: number;
    attemptId?: number;
    language: CodingLanguage;
    sourceCode: string;
  }): Promise<CodingSubmission> {
    const { data } = await apiClient.post<CodingSubmission>('/coding/run', payload, {
      timeout: 120000,
      headers: { 'Cache-Control': 'no-store' },
    });
    return data;
  },

  async runCustomInput(payload: {
    problemId: number;
    language: CodingLanguage;
    sourceCode: string;
    customInput: string;
    expectedOutput?: string;
  }): Promise<CodingSubmission> {
    const { data } = await apiClient.post<CodingSubmission>('/coding/run-custom', payload, {
      timeout: 120000,
      headers: { 'Cache-Control': 'no-store' },
    });
    return data;
  },

  async submitSolution(payload: {
    problemId: number;
    attemptId?: number;
    language: CodingLanguage;
    sourceCode: string;
  }): Promise<CodingSubmission> {
    const { data } = await apiClient.post<CodingSubmission>('/coding/submit', payload, {
      timeout: 120000,
      headers: { 'Cache-Control': 'no-store' },
    });
    return data;
  },

  async listProblemSubmissions(problemId: number): Promise<CodingSubmission[]> {
    const { data } = await apiClient.get<CodingSubmission[]>(
      `/coding/problems/${problemId}/submissions`
    );
    return data;
  },

  async getSubmission(submissionId: number): Promise<CodingSubmission> {
    const { data } = await apiClient.get<CodingSubmission>(`/coding/submissions/${submissionId}`);
    return data;
  },

  async generateProblem(payload: {
    topic: string;
    difficulty: DifficultyLevel;
  }): Promise<CodingProblem> {
    const { data } = await apiClient.post<CodingProblem>('/coding/generate', payload, {
      timeout: 120000,
    });
    return data;
  },
};
