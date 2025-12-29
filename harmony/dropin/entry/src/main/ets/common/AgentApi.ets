import http from '@ohos.net.http';

export interface AgentChatRequest {
  userId: string;
  sessionId?: string;
  message: string;
  intent?: string;
  writing?: {
    task: string;
    text: string;
  };
}

export interface AgentChatResponse {
  ok?: boolean;
  sessionId?: string;
  assistantMessage?: string;
  profile?: object;
  plan?: object;
  writingFeedback?: object;
}

export async function agentChat(baseUrl: string, req: AgentChatRequest): Promise<AgentChatResponse> {
  const url = normalizeBaseUrl(baseUrl) + '/v1/agent/chat'

  const client = http.createHttp();
  try {
    const resp = await client.request(url, {
      method: http.RequestMethod.POST,
      header: {
        'Content-Type': 'application/json'
      },
      extraData: JSON.stringify(req),
      connectTimeout: 15000,
      readTimeout: 20000,
    });

    const status = resp.responseCode;
    const data = typeof resp.result === 'string' ? resp.result : JSON.stringify(resp.result);

    if (status < 200 || status >= 300) {
      throw new Error(`HTTP ${status}: ${data}`);
    }

    return JSON.parse(data) as AgentChatResponse;
  } finally {
    client.destroy();
  }
}

function normalizeBaseUrl(baseUrl: string): string {
  let s = (baseUrl || '').trim();
  while (s.endsWith('/')) {
    s = s.slice(0, -1);
  }
  return s;
}
