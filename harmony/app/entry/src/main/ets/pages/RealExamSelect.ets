import router from '@ohos.router';

@Entry
@Component
struct RealExamSelectPage {
  build() {
    Column({ space: 12 }) {
      Text('真题选择占位')
        .fontSize(20)
        .fontWeight(FontWeight.Bold)
      Text('TODO: 选择真题套卷，传递到播放器。')
        .fontSize(14)
      Button('返回').onClick(() => router.back())
    }
    .padding(16)
    .width('100%')
    .height('100%')
  }
}
