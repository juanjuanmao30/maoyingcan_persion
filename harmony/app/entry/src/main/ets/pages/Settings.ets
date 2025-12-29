import router from '@ohos.router';
import promptAction from '@ohos.promptAction';
import { loadSettings, saveBaseUrl, saveToken } from '../common/storage/SettingsStore';
import { Env } from '../common/config/env';

@Entry
@Component
struct SettingsPage {
  @State baseUrl: string = Env.defaultBaseUrl;
  @State token: string = '';
  @State loading: boolean = true;

  async aboutToAppear() {
    const s = await loadSettings();
    this.baseUrl = s.baseUrl;
    this.token = s.token ?? '';
    this.loading = false;
  }

  private async save() {
    this.loading = true;
    try {
      await saveBaseUrl(this.baseUrl.trim());
      await saveToken(this.token.trim() || undefined);
      promptAction.showToast({ message: '已保存后端地址/Token' });
      router.back();
    } catch (e) {
      const msg = e instanceof Error ? e.message : String(e);
      promptAction.showToast({ message: `保存失败: ${msg}` });
    } finally {
      this.loading = false;
    }
  }

  build() {
    Column({ space: 12 }) {
      Text('设置')
        .fontSize(20)
        .fontWeight(FontWeight.Bold)

      Text('后端 Base URL')
        .fontSize(14)
      TextInput({ text: this.baseUrl, placeholder: Env.defaultBaseUrl })
        .onChange(v => this.baseUrl = v)

      Text('Auth Token（可选，Bearer）')
        .fontSize(14)
      TextInput({ text: this.token, placeholder: '可留空' })
        .onChange(v => this.token = v)

      Button(this.loading ? '保存中…' : '保存')
        .enabled(!this.loading)
        .onClick(() => this.save())

      Button('返回').onClick(() => router.back())
    }
    .padding(16)
    .width('100%')
    .height('100%')
  }
}
