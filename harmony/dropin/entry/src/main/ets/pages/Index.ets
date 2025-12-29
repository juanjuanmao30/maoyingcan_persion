import promptAction from '@ohos.promptAction';
import { agentChat } from '../common/AgentApi';

@Entry
@Component
struct Index {
  @State baseUrl: string = 'http://10.0.2.2:3000';
  @State input: string = '';
  @State output: string = '';
  @State sessionId: string = '';
  @State loading: boolean = false;

  private stableUserId(): string {
    // 最简：用固定前缀 + 时间戳片段；需要更稳定可接入设备标识/本地持久化
    return 'harmony_user';
  }

  private async send() {
    if (!this.baseUrl.trim()) {
      promptAction.showToast({ message: '请先填写后端地址' });
      return;
    }
    if (!this.input.trim()) {
      promptAction.showToast({ message: '请输入内容' });
      return;
    }

    this.loading = true;
    try {
      const resp = await agentChat(this.baseUrl, {
        userId: this.stableUserId(),
        sessionId: this.sessionId || undefined,
        message: this.input,
        intent: 'chat'
      });

      if (resp.sessionId) {
        this.sessionId = resp.sessionId;
      }

      const text = resp.assistantMessage ?? JSON.stringify(resp);
      this.output = text;
    } catch (e) {
      const msg = (e as Error)?.message ?? String(e);
      this.output = `请求失败：${msg}`;
    } finally {
      this.loading = false;
    }
  }

  build() {
    Column({ space: 12 }) {
      Text('AI 学习助手（HarmonyOS 端最小页）')
        .fontSize(18)
        .fontWeight(FontWeight.Bold)

      TextInput({ text: this.baseUrl, placeholder: '后端地址，例如 http://10.0.2.2:3000' })
        .onChange(v => this.baseUrl = v)

      TextInput({ text: this.input, placeholder: '输入要发送的内容' })
        .onChange(v => this.input = v)

      Button(this.loading ? '发送中…' : '发送')
        .enabled(!this.loading)
        .onClick(() => this.send())

      Text('返回：')
        .fontSize(14)
        .fontWeight(FontWeight.Medium)

      Scroll() {
        Text(this.output)
          .fontSize(14)
      }
      .height('55%')
      .border({ width: 1, color: 0xFFE0E0E0 })
      .padding(8)
    }
    .padding(16)
    .width('100%')
    .height('100%')
  }
}
