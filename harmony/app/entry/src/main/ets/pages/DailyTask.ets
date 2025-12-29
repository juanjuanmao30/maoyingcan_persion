import router from '@ohos.router';
import promptAction from '@ohos.promptAction';
import { PlanRepository } from '../common/storage/PlanRepository';
import { DailyTask } from '../common/models';

const repo = new PlanRepository();

@Entry
@Component
struct DailyTaskPage {
  @State tasks: DailyTask[] = [];
  @State loading: boolean = true;

  async aboutToAppear() {
    await this.reload();
  }

  private async reload() {
    this.loading = true;
    try {
      this.tasks = await repo.listDailyTasks();
    } finally {
      this.loading = false;
    }
  }

  private async toggle(task: DailyTask) {
    await repo.toggleDailyTask(task.title, !task.completed);
    promptAction.showToast({ message: '已更新' });
    await this.reload();
  }

  private async quickAdd() {
    const title = `任务-${Date.now()}`;
    await repo.upsertDailyTask({ title, description: '快速添加', type: 'temp', completed: false });
    await this.reload();
  }

  build() {
    Column({ space: 12 }) {
      Text('日常任务')
        .fontSize(20)
        .fontWeight(FontWeight.Bold)

      Button('快速添加示例任务').onClick(() => this.quickAdd())

      if (this.loading) {
        Text('加载中…')
      } else if (!this.tasks || this.tasks.length === 0) {
        Text('暂无任务')
      } else {
        List() {
          ForEach(this.tasks, (t: DailyTask) => {
            ListItem() {
              Row({ space: 8, alignItems: VerticalAlign.Center }) {
                Checkbox({ checked: t.completed }).onChange(() => this.toggle(t))
                Column({ space: 2 }) {
                  Text(t.title).fontSize(16)
                  Text(`${t.type ?? ''} ${t.description ?? ''}`).fontSize(12)
                }
              }
              .padding(8)
            }
          })
        }
        .height('60%')
      }

      Button('返回').onClick(() => router.back())
    }
    .padding(16)
    .width('100%')
    .height('100%')
  }
}
