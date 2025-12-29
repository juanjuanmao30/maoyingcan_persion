import router from '@ohos.router';
import promptAction from '@ohos.promptAction';
import { PlanRepository } from '../common/storage/PlanRepository';

const repo = new PlanRepository();

@Entry
@Component
struct AddStudyPlanPage {
  @State title: string = '';
  @State category: string = '';
  @State description: string = '';
  @State priority: string = '';
  @State status: string = '';
  @State saving: boolean = false;

  private async save() {
    if (!this.title.trim()) {
      promptAction.showToast({ message: '请输入标题' });
      return;
    }
    this.saving = true;
    try {
      await repo.addPlan({
        title: this.title.trim(),
        category: this.category.trim(),
        description: this.description.trim(),
        priority: this.priority.trim(),
        status: this.status.trim() || '未开始',
        progress: 0,
        activeToday: false,
      });
      promptAction.showToast({ message: '已保存计划' });
      router.back();
    } catch (e) {
      const msg = e instanceof Error ? e.message : String(e);
      promptAction.showToast({ message: `保存失败: ${msg}` });
    } finally {
      this.saving = false;
    }
  }

  build() {
    Column({ space: 12 }) {
      Text('添加学习计划')
        .fontSize(20)
        .fontWeight(FontWeight.Bold)

      TextInput({ text: this.title, placeholder: '标题' }).onChange(v => this.title = v)
      TextInput({ text: this.category, placeholder: '类别（可选）' }).onChange(v => this.category = v)
      TextInput({ text: this.priority, placeholder: '优先级（可选）' }).onChange(v => this.priority = v)
      TextInput({ text: this.status, placeholder: '状态，例如 未开始/进行中/已完成' }).onChange(v => this.status = v)
      TextInput({ text: this.description, placeholder: '描述（可选）' }).onChange(v => this.description = v)

      Row({ space: 12 }) {
        Button(this.saving ? '保存中…' : '保存').enabled(!this.saving).onClick(() => this.save())
        Button('取消').onClick(() => router.back())
      }
    }
    .padding(16)
    .width('100%')
    .height('100%')
  }
}
