import relationalStore from '@ohos.data.relationalStore';
import { getRdbStore } from './Database';
import { StudyPlan, DailyTask } from '../models';

function toIntBool(v?: boolean): number {
  return v ? 1 : 0;
}

function fromIntBool(v?: number): boolean {
  return v === 1;
}

export class PlanRepository {
  private store?: relationalStore.RdbStore;

  private async ensureStore(): Promise<relationalStore.RdbStore> {
    if (!this.store) {
      this.store = await getRdbStore();
    }
    return this.store;
  }

  async listPlans(): Promise<StudyPlan[]> {
    const db = await this.ensureStore();
    const resultSet = await db.querySql('SELECT * FROM study_plan ORDER BY id DESC');
    const rows: StudyPlan[] = [];
    while (resultSet.goToNextRow()) {
      rows.push({
        id: resultSet.getLong(resultSet.getColumnIndex('id')),
        title: resultSet.getString(resultSet.getColumnIndex('title')),
        category: resultSet.getString(resultSet.getColumnIndex('category')),
        description: resultSet.getString(resultSet.getColumnIndex('description')),
        timeRange: resultSet.getString(resultSet.getColumnIndex('time_range')),
        duration: resultSet.getString(resultSet.getColumnIndex('duration')),
        progress: resultSet.getLong(resultSet.getColumnIndex('progress')) as number,
        priority: resultSet.getString(resultSet.getColumnIndex('priority')),
        status: resultSet.getString(resultSet.getColumnIndex('status')),
        activeToday: fromIntBool(resultSet.getLong(resultSet.getColumnIndex('active_today')) as number),
        accumulatedStudyMillis: resultSet.getLong(resultSet.getColumnIndex('accumulated_study_millis')),
        plannedMinutesPerSession: resultSet.getLong(resultSet.getColumnIndex('planned_minutes_per_session')) as number,
        daysPerWeek: resultSet.getLong(resultSet.getColumnIndex('days_per_week')) as number,
        startDate: resultSet.getString(resultSet.getColumnIndex('start_date')),
        endDate: resultSet.getString(resultSet.getColumnIndex('end_date')),
        stage: resultSet.getString(resultSet.getColumnIndex('stage')),
      });
    }
    resultSet.close();
    return rows;
  }

  async addPlan(plan: StudyPlan): Promise<number> {
    const db = await this.ensureStore();
    const valueBucket: relationalStore.ValuesBucket = {
      title: plan.title,
      category: plan.category ?? '',
      description: plan.description ?? '',
      time_range: plan.timeRange ?? '',
      duration: plan.duration ?? '',
      progress: plan.progress ?? 0,
      priority: plan.priority ?? '',
      status: plan.status ?? '',
      active_today: toIntBool(plan.activeToday),
      accumulated_study_millis: plan.accumulatedStudyMillis ?? 0,
      planned_minutes_per_session: plan.plannedMinutesPerSession ?? 0,
      days_per_week: plan.daysPerWeek ?? 0,
      start_date: plan.startDate ?? '',
      end_date: plan.endDate ?? '',
      stage: plan.stage ?? '',
    };
    return db.insert('study_plan', valueBucket);
  }

  async deletePlan(id: number): Promise<number> {
    const db = await this.ensureStore();
    return db.delete('study_plan', 'id = ?', [id.toString()]);
  }

  async listDailyTasks(): Promise<DailyTask[]> {
    const db = await this.ensureStore();
    const rs = await db.querySql('SELECT * FROM daily_task ORDER BY id DESC');
    const rows: DailyTask[] = [];
    while (rs.goToNextRow()) {
      rows.push({
        title: rs.getString(rs.getColumnIndex('title')),
        description: rs.getString(rs.getColumnIndex('description')),
        type: rs.getString(rs.getColumnIndex('type')),
        completed: fromIntBool(rs.getLong(rs.getColumnIndex('completed')) as number),
      });
    }
    rs.close();
    return rows;
  }

  async upsertDailyTask(task: DailyTask): Promise<number> {
    const db = await this.ensureStore();
    // 简单 upsert：先尝试更新，若无行受影响则插入。
    const updateCount = await db.update('daily_task', {
      description: task.description,
      type: task.type,
      completed: toIntBool(task.completed),
    }, 'title = ?', [task.title]);
    if (updateCount === 0) {
      return db.insert('daily_task', {
        title: task.title,
        description: task.description,
        type: task.type,
        completed: toIntBool(task.completed),
      });
    }
    return updateCount;
  }

  async toggleDailyTask(title: string, completed: boolean): Promise<number> {
    const db = await this.ensureStore();
    return db.update('daily_task', { completed: toIntBool(completed) }, 'title = ?', [title]);
  }
}
