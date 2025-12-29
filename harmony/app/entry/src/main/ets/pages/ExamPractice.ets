import router from '@ohos.router';

@Entry
@Component
struct ExamPracticePage {
  build() {
    Column({ space: 12 }) {
      Text('考试练习占位')
        .fontSize(20)
        .fontWeight(FontWeight.Bold)
      Text('TODO: 题目列表、答题记录、评分显示。')
        .fontSize(14)
      Button('返回').onClick(() => router.back())
    }
    .padding(16)
    .width('100%')
    .height('100%')
  }
}
