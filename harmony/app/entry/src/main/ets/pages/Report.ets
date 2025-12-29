import router from '@ohos.router';

@Entry
@Component
struct ReportPage {
  build() {
    Column({ space: 12 }) {
      Text('学习报告占位')
        .fontSize(20)
        .fontWeight(FontWeight.Bold)
      Text('TODO: 图表/统计展示学习时长、完成度。')
        .fontSize(14)
      Button('返回').onClick(() => router.back())
    }
    .padding(16)
    .width('100%')
    .height('100%')
  }
}
