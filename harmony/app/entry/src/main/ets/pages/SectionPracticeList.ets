import router from '@ohos.router';

@Entry
@Component
struct SectionPracticeListPage {
  build() {
    Column({ space: 12 }) {
      Text('章节练习列表占位')
        .fontSize(20)
        .fontWeight(FontWeight.Bold)
      Text('TODO: 按章节展示题目，跳转练习。')
        .fontSize(14)
      Button('返回').onClick(() => router.back())
    }
    .padding(16)
    .width('100%')
    .height('100%')
  }
}
