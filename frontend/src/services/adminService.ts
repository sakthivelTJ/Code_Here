import { apiClient } from './apiClient';
import {
  AdminDashboardData,
  AdminUserItem,
  SystemSettingsData,
} from '../types/admin';
import { ExamMode, ExamPack } from '../types/exam';

export const adminService = {
  async getDashboard(): Promise<AdminDashboardData> {
    const { data } = await apiClient.get<AdminDashboardData>('/admin/dashboard');
    return data;
  },

  async listUsers(): Promise<AdminUserItem[]> {
    const { data } = await apiClient.get<AdminUserItem[]>('/admin/users');
    return data;
  },

  async updateUser(
    userId: number,
    payload: { enabled?: boolean; role?: 'ROLE_CANDIDATE' | 'ROLE_ADMIN' }
  ): Promise<AdminUserItem> {
    const { data } = await apiClient.patch<AdminUserItem>(`/admin/users/${userId}`, payload);
    return data;
  },

  async listExamPacks(): Promise<ExamPack[]> {
    const { data } = await apiClient.get<ExamPack[]>('/admin/exam-packs');
    return data;
  },

  async updateExamPack(
    examId: number,
    payload: {
      totalDurationMinutes: number;
      examMode: ExamMode;
      sectionNavigationLocked: boolean;
      shuffleOptions: boolean;
      negativeMarkingEnabled: boolean;
      active: boolean;
      sections: Array<{
        sectionId: number;
        questionCount: number;
        durationMinutes: number;
        marksPerQuestion: number;
        negativeMarksPerQuestion: number;
      }>;
    }
  ): Promise<ExamPack> {
    const { data } = await apiClient.put<ExamPack>(`/admin/exam-settings/${examId}`, payload);
    return data;
  },

  async getSettings(): Promise<SystemSettingsData> {
    const { data } = await apiClient.get<SystemSettingsData>('/admin/settings');
    return data;
  },

  async updateSettings(payload: SystemSettingsData): Promise<SystemSettingsData> {
    const { data } = await apiClient.put<SystemSettingsData>('/admin/settings', payload);
    return data;
  },
};
