// Harmony端与Android端共享的数据契约，便于两端对齐接口字段。

export type ChatMessageType = 0 | 1; // 0=发送，1=接收

export interface ChatMessage {
  type: ChatMessageType;
  content: string;
  timestamp: number; // 毫秒时间戳
}

export interface StudyPlan {
  id?: number;
  title: string;
  category?: string;
  description?: string;
  timeRange?: string;
  duration?: string;
  progress?: number;
  priority?: string;
  status?: string;
  activeToday?: boolean;
  accumulatedStudyMillis?: number;
  plannedMinutesPerSession?: number;
  daysPerWeek?: number;
}

export interface DailyTask {
  title: string;
  description: string;
  type: string;
  completed: boolean;
}

export interface DailySentenceVocabulary {
  word: string;
  meaning: string;
}

export interface DailySentence {
  englishText: string;
  chineseText: string;
  author?: string;
  date?: string;
  vocabularyList?: DailySentenceVocabulary[];
  isFavorited?: boolean;
}

// 用于对话式规划的用户画像输入
export interface UserProfile {
  goalExam?: string;
  goalScore?: string;
  examDate?: string;
  weakSkills?: string[];
  strongSkills?: string[];
  dailyMinutes?: number;
  daysPerWeek?: number;
  preference?: string;
  writingSample?: string;
}
