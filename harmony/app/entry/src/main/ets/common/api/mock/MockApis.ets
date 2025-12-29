import { StudyPlan, DailyTask, DailySentence, UserProfile } from '../../models';
import { TranslateResponse, TranslateRequest } from '../TranslationApi';
import { LoginResponse } from '../UserApi';

// 内存数据，进程重启后重置。
const plans: StudyPlan[] = [
  { id: 1, title: 'Mock 词汇计划', description: '每天 20 个单词', priority: '高', status: '进行中', progress: 30 },
  { id: 2, title: 'Mock 听力计划', description: '每天 30 分钟听力', priority: '中', status: '未开始', progress: 0 },
];

const tasks: DailyTask[] = [
  { title: 'Mock-阅读', description: '阅读 1 篇英文文章', type: 'reading', completed: false },
  { title: 'Mock-口语', description: '复述新闻 5 分钟', type: 'speaking', completed: true },
];

const dailySentence: DailySentence = {
  englishText: 'Stay hungry, stay foolish.',
  chineseText: '求知若饥，虚心若愚。',
  author: 'Steve Jobs',
  date: '2024-01-01',
  vocabularyList: [
    { word: 'hungry', meaning: '饥饿的' },
    { word: 'foolish', meaning: '愚蠢的' },
  ],
  isFavorited: false,
};

export class MockPlanApi {
  async listPlans(): Promise<StudyPlan[]> {
    return plans;
  }

  async createPlan(plan: StudyPlan): Promise<StudyPlan> {
    const id = (plans[plans.length - 1]?.id ?? 0) + 1;
    const saved = { ...plan, id };
    plans.push(saved);
    return saved;
  }

  async updatePlan(id: number, plan: Partial<StudyPlan>): Promise<StudyPlan> {
    const idx = plans.findIndex(p => p.id === id);
    if (idx >= 0) {
      plans[idx] = { ...plans[idx], ...plan };
      return plans[idx];
    }
    throw new Error('plan not found');
  }

  async deletePlan(id: number): Promise<void> {
    const idx = plans.findIndex(p => p.id === id);
    if (idx >= 0) plans.splice(idx, 1);
  }

  async listDailyTasks(): Promise<DailyTask[]> {
    return tasks;
  }

  async toggleTask(title: string, completed: boolean): Promise<void> {
    const t = tasks.find(x => x.title === title);
    if (t) t.completed = completed;
  }

  async fetchDailySentence(): Promise<DailySentence> {
    return dailySentence;
  }
}

export class MockUserApi {
  async login(username: string, password: string): Promise<LoginResponse> {
    return { token: 'mock-token', profile: { goalExam: 'CET6', goalScore: '550', dailyMinutes: 60, daysPerWeek: 5 } as UserProfile };
  }

  async register(username: string, password: string): Promise<void> {
    return;
  }

  async fetchProfile(): Promise<UserProfile> {
    return { goalExam: 'CET6', goalScore: '550', dailyMinutes: 60, daysPerWeek: 5 };
  }

  async updateProfile(profile: Partial<UserProfile>): Promise<UserProfile> {
    return { ...profile } as UserProfile;
  }
}

export interface ExamMeta {
  id: string;
  title: string;
  type?: string;
}

export class MockExamApi {
  async listMockExams(): Promise<ExamMeta[]> {
    return [ { id: 'mock-1', title: 'Mock 模考 1', type: 'mock' } ];
  }
  async listRealExams(): Promise<ExamMeta[]> {
    return [ { id: 'real-1', title: '真题 2023-12', type: 'real' } ];
  }
  async listSectionPractices(): Promise<ExamMeta[]> {
    return [ { id: 'sec-1', title: '听力练习', type: 'section' } ];
  }
  async fetchExamPaper(id: string): Promise<unknown> {
    return { id, questions: [] };
  }
  async submitAnswers(id: string, answers: unknown): Promise<unknown> {
    return { id, score: 100, answers };
  }
}

export class MockTranslationApi {
  async translateText(req: TranslateRequest): Promise<TranslateResponse> {
    return { translatedText: `[mock-${req.targetLang ?? 'en'}] ${req.text}` };
  }

  async translateOcr(imageBase64: string, targetLang?: string): Promise<TranslateResponse> {
    return { translatedText: `[mock-ocr-${targetLang ?? 'en'}] (image length ${imageBase64.length})` };
  }
}
