import router from '@ohos.router';

@Entry
@Component
struct DailySentencePage {
  build() {
    Column({ space: 12 }) {
      Text('每日一句占位')
        .fontSize(20)
        .fontWeight(FontWeight.Bold)
      Text('TODO: 展示英文/中文、收藏、词汇列表。')
        .fontSize(14)
      Button('返回').onClick(() => router.back())
    }
    .padding(16)
    .width('100%')
    .height('100%')
  }
}
