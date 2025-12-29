import router from '@ohos.router';

@Entry
@Component
struct MainPage {
  build() {
    Column({ space: 12 }) {
      Text('主页 / Dashboard 占位')
        .fontSize(20)
        .fontWeight(FontWeight.Bold)
      Text('TODO: 汇总今日任务、计划进度、快捷入口。')
        .fontSize(14)
      Button('返回').onClick(() => router.back())
    }
    .padding(16)
    .width('100%')
    .height('100%')
  }
}
