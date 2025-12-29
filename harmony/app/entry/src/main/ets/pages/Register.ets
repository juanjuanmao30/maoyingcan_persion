import router from '@ohos.router';

@Entry
@Component
struct RegisterPage {
  build() {
    Column({ space: 12 }) {
      Text('注册占位')
        .fontSize(20)
        .fontWeight(FontWeight.Bold)
      Text('TODO: 录入注册信息，完成后跳转登录/主页。')
        .fontSize(14)
      Button('返回').onClick(() => router.back())
    }
    .padding(16)
    .width('100%')
    .height('100%')
  }
}
