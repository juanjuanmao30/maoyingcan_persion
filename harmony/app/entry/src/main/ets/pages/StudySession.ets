import router from '@ohos.router';

@Entry
@Component
struct StudySessionPage {
  build() {
    Column({ space: 12 }) {
      Text('学习会话占位')
        .fontSize(20)
        .fontWeight(FontWeight.Bold)
      Text('TODO: 计时、学习进度记录、会话控制。')
        .fontSize(14)
      Button('返回').onClick(() => router.back())
    }
    .padding(16)
    .width('100%')
    .height('100%')
  }
}
