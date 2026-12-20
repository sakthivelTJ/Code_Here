import { apiClient } from './apiClient';
import { HealthStatus } from '../types/auth';

export const healthService = {
  async getHealth(): Promise<HealthStatus> {
    const { data } = await apiClient.get<HealthStatus>('/health');
    return data;
  },
};
