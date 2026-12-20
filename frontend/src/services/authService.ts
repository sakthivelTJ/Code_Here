import { apiClient } from './apiClient';
import {
  AuthResponse,
  LoginPayload,
  RegisterPayload,
  UpdateProfilePayload,
  UserProfileData,
} from '../types/auth';

export const authService = {
  async register(payload: RegisterPayload): Promise<AuthResponse> {
    const { data } = await apiClient.post<AuthResponse>('/auth/register', payload);
    return data;
  },

  async login(payload: LoginPayload): Promise<AuthResponse> {
    const { data } = await apiClient.post<AuthResponse>('/auth/login', payload);
    return data;
  },

  async getCurrentUser(): Promise<UserProfileData> {
    const { data } = await apiClient.get<UserProfileData>('/users/me');
    return data;
  },

  async updateProfile(payload: UpdateProfilePayload): Promise<UserProfileData> {
    const { data } = await apiClient.put<UserProfileData>('/users/me', payload);
    return data;
  },
};
