import { ApiClient } from './ApiClient';
import { UserProfile } from '../models';

export interface LoginResponse {
  token: string;
  profile?: UserProfile;
}

// 用户/账号相关接口占位。
export class UserApi {
  constructor(private client: ApiClient) {}

  async login(username: string, password: string): Promise<LoginResponse> {
    return this.client.post<LoginResponse>('/api/auth/login', { username, password });
  }

  async register(username: string, password: string): Promise<void> {
    return this.client.post<void>('/api/auth/register', { username, password });
  }

  async fetchProfile(): Promise<UserProfile> {
    return this.client.get<UserProfile>('/api/user/profile');
  }

  async updateProfile(profile: Partial<UserProfile>): Promise<UserProfile> {
    return this.client.put<UserProfile>('/api/user/profile', profile);
  }
}
