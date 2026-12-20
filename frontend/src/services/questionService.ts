import { apiClient } from './apiClient';
import {
  BulkImportResult,
  CategoryItem,
  CreateQuestionPayload,
  DifficultyLevel,
  ExamSection,
  PageResponse,
  QuestionBankStats,
  QuestionItem,
  QuestionStatus,
  SourceType,
} from '../types/question';

export interface QuestionFilterParams {
  section?: ExamSection | '';
  difficulty?: DifficultyLevel | '';
  status?: QuestionStatus | '';
  sourceType?: SourceType | '';
  topic?: string;
  search?: string;
  page?: number;
  size?: number;
}

export const questionService = {
  async listQuestions(params: QuestionFilterParams = {}): Promise<PageResponse<QuestionItem>> {
    const cleanParams: Record<string, string | number> = {};
    if (params.section) cleanParams.section = params.section;
    if (params.difficulty) cleanParams.difficulty = params.difficulty;
    if (params.status) cleanParams.status = params.status;
    if (params.sourceType) cleanParams.sourceType = params.sourceType;
    if (params.topic?.trim()) cleanParams.topic = params.topic.trim();
    if (params.search?.trim()) cleanParams.search = params.search.trim();
    cleanParams.page = params.page ?? 0;
    cleanParams.size = params.size ?? 15;

    const { data } = await apiClient.get<PageResponse<QuestionItem>>('/questions', {
      params: cleanParams,
    });
    return data;
  },

  async getCategories(section?: ExamSection): Promise<CategoryItem[]> {
    const { data } = await apiClient.get<CategoryItem[]>('/questions/categories', {
      params: section ? { section } : undefined,
    });
    return data;
  },

  async getStats(): Promise<QuestionBankStats> {
    const { data } = await apiClient.get<QuestionBankStats>('/questions/stats');
    return data;
  },

  async createQuestion(payload: CreateQuestionPayload): Promise<QuestionItem> {
    const { data } = await apiClient.post<QuestionItem>('/questions', payload);
    return data;
  },

  async updateQuestion(id: number, payload: CreateQuestionPayload): Promise<QuestionItem> {
    const { data } = await apiClient.put<QuestionItem>(`/questions/${id}`, payload);
    return data;
  },

  async updateStatus(id: number, status: QuestionStatus): Promise<QuestionItem> {
    const { data } = await apiClient.patch<QuestionItem>(`/questions/${id}/status`, { status });
    return data;
  },

  async deleteQuestion(id: number): Promise<void> {
    await apiClient.delete(`/questions/${id}`);
  },

  async importJson(payload: CreateQuestionPayload[]): Promise<BulkImportResult> {
    const { data } = await apiClient.post<BulkImportResult>('/questions/import/json', payload);
    return data;
  },

  async importCsv(file: File): Promise<BulkImportResult> {
    const formData = new FormData();
    formData.append('file', file);
    const { data } = await apiClient.post<BulkImportResult>('/questions/import/csv', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    return data;
  },
};
