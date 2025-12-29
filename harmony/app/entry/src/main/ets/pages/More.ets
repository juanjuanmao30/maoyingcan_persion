import router from '@ohos.router';

@Entry
@Component
struct MorePage {
  build() {
    Column({ space: 12 }) {
      Text('更多占位')
        .fontSize(20)
        .fontWeight(FontWeight.Bold)
      Text('TODO: 关于、反馈、帮助等次级入口。')
        .fontSize(14)
      Button('返回').onClick(() => router.back())
    }
    .padding(16)
    .width('100%')
    .height('100%')
  }
}
