import router from '@ohos.router';

@Entry
@Component
struct EditProfilePage {
  build() {
    Column({ space: 12 }) {
      Text('编辑资料占位')
        .fontSize(20)
        .fontWeight(FontWeight.Bold)
      Text('TODO: 编辑昵称、头像、偏好并保存。')
        .fontSize(14)
      Button('返回').onClick(() => router.back())
    }
    .padding(16)
    .width('100%')
    .height('100%')
  }
}
