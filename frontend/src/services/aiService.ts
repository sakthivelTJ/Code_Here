import { apiClient } from './apiClient';
import {
  GenerationLog,
  GenerationStatus,
  PatternProfile,
  ValidationResultItem,
} from '../types/ai';
import { DifficultyLevel, ExamSection, SourceType } from '../types/question';

export const aiService = {
  async getStatus(): Promise<GenerationStatus> {
    const { data } = await apiClient.get<GenerationStatus>('/ai/generation-status');
    return data;
  },

  async getPatterns(): Promise<PatternProfile[]> {
    const { data } = await apiClient.get<PatternProfile[]>('/ai/patterns');
    return data;
  },

  async generateBatch(payload: {
    section: ExamSection;
    topic: string;
    difficulty: DifficultyLevel;
    count: number;
    sourceType: SourceType;
    autoApproveValidated: boolean;
  }): Promise<GenerationLog> {
    const { data } = await apiClient.post<GenerationLog>('/ai/generate-questions', payload, {
      timeout: 120000,
    });
    return data;
  },

  async getValidationLogs(): Promise<ValidationResultItem[]> {
    const { data } = await apiClient.get<ValidationResultItem[]>('/ai/validation-logs');
    return data;
  },
};
