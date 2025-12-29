import router from '@ohos.router';

@Entry
@Component
struct ProfilePage {
  build() {
    Column({ space: 12 }) {
      Text('个人资料占位')
        .fontSize(20)
        .fontWeight(FontWeight.Bold)
      Text('TODO: 展示用户信息，提供编辑入口。')
        .fontSize(14)
      Button('返回').onClick(() => router.back())
    }
    .padding(16)
    .width('100%')
    .height('100%')
  }
}
