import { apiClient } from './apiClient';
import {
  AdaptiveProfile,
  AnalyticsDashboard,
  RecommendationsData,
  WeaknessReport,
} from '../types/analytics';
import { ExamSection } from '../types/question';

export const analyticsService = {
  async getDashboard(): Promise<AnalyticsDashboard> {
    const { data } = await apiClient.get<AnalyticsDashboard>('/analytics/dashboard');
    return data;
  },

  async getWeaknesses(): Promise<WeaknessReport> {
    const { data } = await apiClient.get<WeaknessReport>('/analytics/weaknesses');
    return data;
  },

  async getRecommendations(): Promise<RecommendationsData> {
    const { data } = await apiClient.get<RecommendationsData>('/analytics/recommendations');
    return data;
  },

  async toggleAdaptive(
    enabled: boolean,
    section?: ExamSection
  ): Promise<AdaptiveProfile[]> {
    const { data } = await apiClient.put<AdaptiveProfile[]>('/analytics/adaptive', {
      section: section ?? null,
      enabled,
    });
    return data;
  },
};
