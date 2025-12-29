import router from '@ohos.router';
import promptAction from '@ohos.promptAction';
import { agentChat } from '../common/AgentApi';
import { loadSettings } from '../common/storage/SettingsStore';
import { PlanRepository } from '../common/storage/PlanRepository';
import { StudyPlan } from '../common/models';

const repo = new PlanRepository();

@Entry
@Component
struct ConversationPlannerPage {
  @State goal: string = 'CET6 550分';
  @State dailyMinutes: string = '60';
  @State daysPerWeek: string = '5';
  @State output: string = '';
  @State loading: boolean = false;

  private stableUserId(): string {
    return 'harmony_user';
  }

  private buildPrompt(): string {
    return `生成学习计划：目标=${this.goal}，每天=${this.dailyMinutes}分钟，每周=${this.daysPerWeek}天。请输出 JSON，形如 {"items":[{"title":"Day1 词汇","description":"20词","startDate":"2024-01-01","endDate":"2024-01-01","stage":"phase1"},...]}`;
  }

  private toNumberOrDefault(text: string, fallback: number): number {
    const n = Number(text);
    if (Number.isFinite(n) && n > 0) return n;
    return fallback;
  }

  private async persistPlan(plan: unknown) {
    // 兼容结构：{items:[{title,description,startDate,endDate,stage,priority,status}]}
    const plans: StudyPlan[] = [];
    if (plan && (plan as Record<string, unknown>).items && Array.isArray((plan as Record<string, unknown>).items)) {
      const items = (plan as { items: unknown[] }).items;
      items.forEach((it, idx) => {
        const obj = it as Record<string, unknown>;
        const title = typeof obj.title === 'string' ? obj.title : typeof it === 'string' ? it as string : `生成计划-${idx + 1}`;
        const description = typeof obj.description === 'string'
          ? obj.description
          : typeof it === 'string'
            ? it as string
            : JSON.stringify(it);
        plans.push({
          title,
          description,
          status: typeof obj.status === 'string' ? obj.status : '未开始',
          priority: typeof obj.priority === 'string' ? obj.priority : '中',
          progress: 0,
          activeToday: false,
          startDate: typeof obj.startDate === 'string' ? obj.startDate : '',
          endDate: typeof obj.endDate === 'string' ? obj.endDate : '',
          stage: typeof obj.stage === 'string' ? obj.stage : '',
        });
      });
    } else if (typeof plan === 'string') {
      plans.push({ title: '生成计划', description: plan, status: '未开始', priority: '中', progress: 0 });
    } else if (plan) {
      plans.push({ title: '生成计划', description: JSON.stringify(plan), status: '未开始', priority: '中', progress: 0 });
    }

    for (const p of plans) {
      await repo.addPlan(p);
    }
    if (plans.length > 0) {
      promptAction.showToast({ message: `已保存 ${plans.length} 条计划` });
    }
  }

  private async generatePlan() {
    this.loading = true;
    try {
      const settings = await loadSettings();
      const baseUrl = settings.baseUrl;
      const prompt = this.buildPrompt();
      const resp = await agentChat(baseUrl, {
        userId: this.stableUserId(),
        message: prompt,
        intent: 'plan',
      });

      if (resp.assistantMessage) {
        this.output = resp.assistantMessage;
      } else if (resp.plan) {
        this.output = JSON.stringify(resp.plan);
      } else {
        this.output = JSON.stringify(resp);
      }

      if (resp.plan) {
        await this.persistPlan(resp.plan);
      }
    } catch (e) {
      const msg = e instanceof Error ? e.message : String(e);
      this.output = `生成失败: ${msg}`;
      promptAction.showToast({ message: this.output });
    } finally {
      this.loading = false;
    }
  }

  build() {
    Column({ space: 12 }) {
      Text('对话式学习计划生成')
        .fontSize(20)
        .fontWeight(FontWeight.Bold)

      Text('目标/考试').fontSize(14)
      TextInput({ text: this.goal, placeholder: '如 CET6 550分 或 IELTS 7.0' })
        .onChange(v => this.goal = v)

      Row({ space: 12 }) {
        Column() {
          Text('每天分钟数').fontSize(14)
          TextInput({ text: this.dailyMinutes, placeholder: '60' }).onChange(v => this.dailyMinutes = v)
        }
        Column() {
          Text('每周天数').fontSize(14)
          TextInput({ text: this.daysPerWeek, placeholder: '5' }).onChange(v => this.daysPerWeek = v)
        }
      }

      Button(this.loading ? '生成中…' : '生成学习计划')
        .enabled(!this.loading)
        .onClick(() => this.generatePlan())

      Text('生成结果').fontSize(14).fontWeight(FontWeight.Medium)
      Scroll() {
        Text(this.output).fontSize(14)
      }
      .height('45%')
      .border({ width: 1, color: 0xFFE0E0E0 })
      .padding(8)

      Button('返回').onClick(() => router.back())
    }
    .padding(16)
    .width('100%')
    .height('100%')
  }
}
