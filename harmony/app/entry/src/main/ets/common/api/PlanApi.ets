import { ApiClient } from './ApiClient';
import { StudyPlan, DailyTask, DailySentence } from '../models';

// 学习计划 / 日常内容相关接口占位，路径需按后端实际路由调整。
export class PlanApi {
  constructor(private client: ApiClient) {}

  async listPlans(): Promise<StudyPlan[]> {
    return this.client.get<StudyPlan[]>('/api/plans');
  }

  async createPlan(plan: StudyPlan): Promise<StudyPlan> {
    return this.client.post<StudyPlan>('/api/plans', plan);
  }

  async updatePlan(id: number, plan: Partial<StudyPlan>): Promise<StudyPlan> {
    return this.client.put<StudyPlan>(`/api/plans/${id}`, plan);
  }

  async deletePlan(id: number): Promise<void> {
    return this.client.del<void>(`/api/plans/${id}`);
  }

  async listDailyTasks(): Promise<DailyTask[]> {
    return this.client.get<DailyTask[]>('/api/daily/tasks');
  }

  async toggleTask(title: string, completed: boolean): Promise<void> {
    return this.client.post<void>('/api/daily/tasks/toggle', { title, completed });
  }

  async fetchDailySentence(): Promise<DailySentence> {
    return this.client.get<DailySentence>('/api/daily/sentence');
  }
}
