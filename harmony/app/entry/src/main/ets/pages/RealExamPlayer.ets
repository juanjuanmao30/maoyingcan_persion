import router from '@ohos.router';

@Entry
@Component
struct RealExamPlayerPage {
  build() {
    Column({ space: 12 }) {
      Text('真题播放占位')
        .fontSize(20)
        .fontWeight(FontWeight.Bold)
      Text('TODO: 播放/展示真题，记录作答。')
        .fontSize(14)
      Button('返回').onClick(() => router.back())
    }
    .padding(16)
    .width('100%')
    .height('100%')
  }
}
