import router from '@ohos.router';

@Entry
@Component
struct WrongQuestionPage {
  build() {
    Column({ space: 12 }) {
      Text('错题本占位')
        .fontSize(20)
        .fontWeight(FontWeight.Bold)
      Text('TODO: 展示错题、解析、复习进度。')
        .fontSize(14)
      Button('返回').onClick(() => router.back())
    }
    .padding(16)
    .width('100%')
    .height('100%')
  }
}
