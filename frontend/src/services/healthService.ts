import { apiClient } from './apiClient';
import { HealthStatus } from '../types/auth';

export const healthService = {
  async getHealth(): Promise<HealthStatus> {
    const { data } = await apiClient.get<HealthStatus>('/health');
    if (
      !data ||
      typeof data !== 'object' ||
      typeof data.status !== 'string' ||
      !data.integrations ||
      typeof data.integrations !== 'object'
    ) {
      throw new Error('Unexpected health response payload.');
    }
    return data;
  },
};
