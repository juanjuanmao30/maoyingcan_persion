import { ApiClient } from './ApiClient';

export interface TranslateRequest {
  text: string;
  sourceLang?: string;
  targetLang?: string;
}

export interface TranslateResponse {
  translatedText: string;
  provider?: string;
}

// 翻译 / OCR 翻译占位接口。
export class TranslationApi {
  constructor(private client: ApiClient) {}

  async translateText(req: TranslateRequest): Promise<TranslateResponse> {
    return this.client.post<TranslateResponse>('/api/translate/text', req);
  }

  async translateOcr(imageBase64: string, targetLang?: string): Promise<TranslateResponse> {
    return this.client.post<TranslateResponse>('/api/translate/ocr', { imageBase64, targetLang });
  }
}
