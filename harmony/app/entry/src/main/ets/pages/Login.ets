import router from '@ohos.router';
import promptAction from '@ohos.promptAction';
import { createApis } from '../common/api/factory';
import { saveToken } from '../common/storage/SettingsStore';

@Entry
@Component
struct LoginPage {
  @State username: string = '';
  @State password: string = '';
  @State loading: boolean = false;

  private async login() {
    if (!this.username.trim() || !this.password.trim()) {
      promptAction.showToast({ message: '请输入账号和密码' });
      return;
    }
    this.loading = true;
    try {
      const { userApi } = await createApis();
      const resp = await userApi.login(this.username.trim(), this.password.trim());
      if (resp.token) {
        await saveToken(resp.token);
        promptAction.showToast({ message: '登录成功' });
        router.back();
      } else {
        promptAction.showToast({ message: '登录未返回 Token' });
      }
    } catch (e) {
      const msg = e instanceof Error ? e.message : String(e);
      promptAction.showToast({ message: `登录失败: ${msg}` });
    } finally {
      this.loading = false;
    }
  }

  build() {
    Column({ space: 12 }) {
      Text('登录')
        .fontSize(20)
        .fontWeight(FontWeight.Bold)

      Text('账号').fontSize(14)
      TextInput({ text: this.username, placeholder: '用户名' }).onChange(v => this.username = v)

      Text('密码').fontSize(14)
      TextInput({ text: this.password, placeholder: '密码', obscureText: true }).onChange(v => this.password = v)

      Button(this.loading ? '登录中…' : '登录')
        .enabled(!this.loading)
        .onClick(() => this.login())

      Button('返回').onClick(() => router.back())
    }
    .padding(16)
    .width('100%')
    .height('100%')
  }
}
