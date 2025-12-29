import router from '@ohos.router';

@Entry
@Component
struct CameraTranslationPage {
  build() {
    Column({ space: 12 }) {
      Text('拍照翻译占位')
        .fontSize(20)
        .fontWeight(FontWeight.Bold)
      Text('TODO: 调用相机，OCR 识别后翻译展示。')
        .fontSize(14)
      Button('返回').onClick(() => router.back())
    }
    .padding(16)
    .width('100%')
    .height('100%')
  }
}
