import router from '@ohos.router';
import promptAction from '@ohos.promptAction';
import { PlanRepository } from '../common/storage/PlanRepository';
import { StudyPlan } from '../common/models';

const repo = new PlanRepository();

@Entry
@Component
struct StudyPlanPage {
  @State plans: StudyPlan[] = [];
  @State loading: boolean = true;

  async aboutToAppear() {
    await this.reload();
  }

  private async reload() {
    this.loading = true;
    try {
      this.plans = await repo.listPlans();
    } finally {
      this.loading = false;
    }
  }

  private async deletePlan(id?: number) {
    if (!id) return;
    await repo.deletePlan(id);
    promptAction.showToast({ message: '已删除计划' });
    await this.reload();
  }

  build() {
    Column({ space: 12 }) {
      Text('学习计划列表')
        .fontSize(20)
        .fontWeight(FontWeight.Bold)

      Row({ space: 12 }) {
        Button('刷新').onClick(() => this.reload())
        Button('添加计划').onClick(() => router.pushUrl({ url: 'pages/AddStudyPlan' }))
        Button('对话生成').onClick(() => router.pushUrl({ url: 'pages/ConversationPlanner' }))
      }

      if (this.loading) {
        Text('加载中…')
      } else if (!this.plans || this.plans.length === 0) {
        Text('暂无计划')
      } else {
        List() {
          ForEach(this.plans, (plan: StudyPlan) => {
            ListItem() {
              Column({ space: 4 }) {
                Text(plan.title).fontSize(16).fontWeight(FontWeight.Medium)
                Text(`${plan.category ?? ''}  ${plan.priority ?? ''}  ${plan.status ?? ''}`)
                  .fontSize(12)
                Text(plan.description ?? '').fontSize(12).lineHeight(16)
                Text(`${plan.startDate ?? ''} ${plan.endDate ? ' - ' + plan.endDate : ''} ${plan.stage ?? ''}`).fontSize(11)
                Row({ space: 8 }) {
                  Button('删除').type(ButtonType.Normal).onClick(() => this.deletePlan(plan.id))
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
