import router from '@ohos.router';

@Entry
@Component
struct MockExamPage {
  build() {
    Column({ space: 12 }) {
      Text('模考占位')
        .fontSize(20)
        .fontWeight(FontWeight.Bold)
      Text('TODO: 模考列表、倒计时、提交评分。')
        .fontSize(14)
      Button('返回').onClick(() => router.back())
    }
    .padding(16)
    .width('100%')
    .height('100%')
  }
}
