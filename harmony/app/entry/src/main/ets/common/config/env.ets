export interface EnvConfig {
  defaultBaseUrl: string;
}

// 默认使用 mock://local，开箱即跑；需要真实后端时在设置页修改。
export const Env: EnvConfig = {
  defaultBaseUrl: 'mock://local',
};
