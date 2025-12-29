import relationalStore from '@ohos.data.relationalStore';

const DB_NAME = 'app.db';
const DB_VERSION = 1;

// 表结构：学习计划
const CREATE_STUDY_PLAN = `CREATE TABLE IF NOT EXISTS study_plan (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  title TEXT NOT NULL,
  category TEXT,
  description TEXT,
  time_range TEXT,
  duration TEXT,
  progress INTEGER,
  priority TEXT,
  status TEXT,
  active_today INTEGER,
  accumulated_study_millis INTEGER,
  planned_minutes_per_session INTEGER,
  days_per_week INTEGER,
  start_date TEXT,
  end_date TEXT,
  stage TEXT
)`;

// 表结构：日常任务
const CREATE_DAILY_TASK = `CREATE TABLE IF NOT EXISTS daily_task (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  title TEXT UNIQUE,
  description TEXT,
  type TEXT,
  completed INTEGER
)`;

let store: relationalStore.RdbStore | undefined;

export async function getRdbStore(): Promise<relationalStore.RdbStore> {
  if (store) {
    return store;
  }
  const config: relationalStore.StoreConfig = {
    name: DB_NAME,
    securityLevel: relationalStore.SecurityLevel.S1,
  };
  store = await relationalStore.getRdbStore(globalThis.abilityContext, config, DB_VERSION);
  await store.executeSql(CREATE_STUDY_PLAN);
  await store.executeSql(CREATE_DAILY_TASK);
  // 兼容老库，尝试补齐新增列，失败可忽略
  try { await store.executeSql('ALTER TABLE study_plan ADD COLUMN start_date TEXT'); } catch (e) {}
  try { await store.executeSql('ALTER TABLE study_plan ADD COLUMN end_date TEXT'); } catch (e) {}
  try { await store.executeSql('ALTER TABLE study_plan ADD COLUMN stage TEXT'); } catch (e) {}
  return store;
}
