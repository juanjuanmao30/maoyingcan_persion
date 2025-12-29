import { ApiClient } from './ApiClient';

export interface ExamMeta {
  id: string;
  title: string;
  type?: string; // mock / real / section
}

export interface AnswerPayload {
  questionId: string;
  answer: string;
}

// 考试/练习相关接口占位。
export class ExamApi {
  constructor(private client: ApiClient) {}

  async listMockExams(): Promise<ExamMeta[]> {
    return this.client.get<ExamMeta[]>('/api/exam/mock');
  }

  async listRealExams(): Promise<ExamMeta[]> {
    return this.client.get<ExamMeta[]>('/api/exam/real');
  }

  async listSectionPractices(): Promise<ExamMeta[]> {
    return this.client.get<ExamMeta[]>('/api/exam/sections');
  }

  async fetchExamPaper(id: string): Promise<unknown> {
    return this.client.get<unknown>(`/api/exam/paper/${id}`);
  }

  async submitAnswers(id: string, answers: AnswerPayload[]): Promise<unknown> {
    return this.client.post<unknown>(`/api/exam/paper/${id}/submit`, { answers });
  }
}
