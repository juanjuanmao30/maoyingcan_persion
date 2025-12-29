import http from '@ohos.net.http';

export interface ApiClientOptions {
  baseUrl: string;
  token?: string;
}

function normalizeBaseUrl(baseUrl: string): string {
  let s = (baseUrl || '').trim();
  while (s.endsWith('/')) {
    s = s.slice(0, -1);
  }
  return s;
}

// 轻量 HTTP 客户端封装，便于后续统一鉴权、日志、错误处理。
export class ApiClient {
  private base: string;
  private token?: string;

  constructor(opts: ApiClientOptions) {
    this.base = normalizeBaseUrl(opts.baseUrl);
    this.token = opts.token;
  }

  setToken(token?: string) {
    this.token = token;
  }

  async get<T>(path: string): Promise<T> {
    return this.request<T>('GET', path);
  }

  async post<T>(path: string, body?: unknown): Promise<T> {
    return this.request<T>('POST', path, body);
  }

  async put<T>(path: string, body?: unknown): Promise<T> {
    return this.request<T>('PUT', path, body);
  }

  async del<T>(path: string): Promise<T> {
    return this.request<T>('DELETE', path);
  }

  private async request<T>(method: 'GET' | 'POST' | 'PUT' | 'DELETE', path: string, body?: unknown): Promise<T> {
    const url = `${this.base}${path.startsWith('/') ? '' : '/'}${path}`;
    const client = http.createHttp();
    try {
      const headers: Record<string, string> = { 'Content-Type': 'application/json' };
      if (this.token) {
        headers['Authorization'] = `Bearer ${this.token}`;
      }

      const resp = await client.request(url, {
        method: method as http.RequestMethod,
        header: headers,
        extraData: body ? JSON.stringify(body) : undefined,
        connectTimeout: 15000,
        readTimeout: 20000,
      });

      const status = resp.responseCode;
      const dataStr = typeof resp.result === 'string' ? resp.result : JSON.stringify(resp.result);
      if (status < 200 || status >= 300) {
        throw new Error(`HTTP ${status}: ${dataStr}`);
      }
      return dataStr ? JSON.parse(dataStr) as T : ({} as T);
    } finally {
      client.destroy();
    }
  }
}
