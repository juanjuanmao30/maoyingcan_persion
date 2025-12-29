import router from '@ohos.router';

@Entry
@Component
struct PersonalizedPlanSetupPage {
  build() {
    Column({ space: 12 }) {
      Text('个性化计划设置占位')
        .fontSize(20)
        .fontWeight(FontWeight.Bold)
      Text('TODO: 用户画像、目标考试、时间偏好等表单。')
        .fontSize(14)
      Button('返回').onClick(() => router.back())
    }
    .padding(16)
    .width('100%')
    .height('100%')
  }
}
