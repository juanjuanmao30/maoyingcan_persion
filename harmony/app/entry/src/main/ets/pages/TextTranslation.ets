import router from '@ohos.router';
import promptAction from '@ohos.promptAction';
import { createApis } from '../common/api/factory';
import { TranslateResponse } from '../common/api/TranslationApi';

@Entry
@Component
struct TextTranslationPage {
  @State input: string = '';
  @State target: string = 'en';
  @State output: string = '';
  @State loading: boolean = false;

  private async translate() {
    if (!this.input.trim()) {
      promptAction.showToast({ message: '请输入要翻译的文本' });
      return;
    }
    this.loading = true;
    try {
      const { translationApi } = await createApis();
      const resp: TranslateResponse = await translationApi.translateText({ text: this.input, targetLang: this.target });
      this.output = resp.translatedText ?? JSON.stringify(resp);
    } catch (e) {
      const msg = e instanceof Error ? e.message : String(e);
      this.output = `翻译失败: ${msg}`;
    } finally {
      this.loading = false;
    }
  }

  build() {
    Column({ space: 12 }) {
      Text('文本翻译')
        .fontSize(20)
        .fontWeight(FontWeight.Bold)

      Text('目标语言（如 en/zh）').fontSize(14)
      TextInput({ text: this.target, placeholder: 'en' }).onChange(v => this.target = v)

      Text('待翻译文本').fontSize(14)
      TextInput({ text: this.input, placeholder: '输入文本' }).onChange(v => this.input = v)

      Button(this.loading ? '翻译中…' : '翻译')
        .enabled(!this.loading)
        .onClick(() => this.translate())

      Text('翻译结果').fontSize(14).fontWeight(FontWeight.Medium)
      Scroll() {
        Text(this.output).fontSize(14)
      }
      .height('45%')
      .border({ width: 1, color: 0xFFE0E0E0 })
      .padding(8)

      Button('返回').onClick(() => router.back())
    }
    .padding(16)
    .width('100%')
    .height('100%')
  }
}
