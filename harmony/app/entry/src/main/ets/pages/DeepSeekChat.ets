import router from '@ohos.router';

@Entry
@Component
struct DeepSeekChatPage {
  build() {
    Column({ space: 12 }) {
      Text('DeepSeek Chat 占位')
        .fontSize(20)
        .fontWeight(FontWeight.Bold)
      Text('TODO: 接入 DeepSeek 模型对话界面。')
        .fontSize(14)
      Button('返回').onClick(() => router.back())
    }
    .padding(16)
    .width('100%')
    .height('100%')
  }
}
