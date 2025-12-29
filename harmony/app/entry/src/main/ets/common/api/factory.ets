import { ApiClient } from './ApiClient';
import { PlanApi } from './PlanApi';
import { UserApi } from './UserApi';
import { ExamApi } from './ExamApi';
import { TranslationApi } from './TranslationApi';
import { loadSettings } from '../storage/SettingsStore';
import { MockPlanApi, MockUserApi, MockExamApi, MockTranslationApi } from './mock/MockApis';

export interface ApiBundle {
  client: ApiClient;
  planApi: PlanApi;
  userApi: UserApi;
  examApi: ExamApi;
  translationApi: TranslationApi;
}

// 从偏好设置加载 baseUrl/token，统一创建各 Api 实例。
export async function createApis(): Promise<ApiBundle> {
  const settings = await loadSettings();
  const useMock = !settings.baseUrl || settings.baseUrl.startsWith('mock');

  if (useMock) {
    // mock 模式：不发网络，返回内存数据，开箱即跑
    const client = new ApiClient({ baseUrl: 'mock://local' });
    // 类型断言以复用 ApiBundle 结构
    return {
      client,
      planApi: new MockPlanApi() as unknown as PlanApi,
      userApi: new MockUserApi() as unknown as UserApi,
      examApi: new MockExamApi() as unknown as ExamApi,
      translationApi: new MockTranslationApi() as unknown as TranslationApi,
    };
  }

  const client = new ApiClient({ baseUrl: settings.baseUrl, token: settings.token });
  return {
    client,
    planApi: new PlanApi(client),
    userApi: new UserApi(client),
    examApi: new ExamApi(client),
    translationApi: new TranslationApi(client),
  };
}
