# Doubao Proxy (示例)

这是一个最小的 Node.js/Express 后端代理示例，用于把移动端对“智能生成学习计划”的请求安全地转发给 Doubao API（或其他内部 LLM 服务），从而避免在客户端暴露 API Key。

## 特性
- 转发 `/v1/generate_study_plan` 请求到 Doubao（当在 `.env` 中配置 `DOUBAO_API_BASE` 和 `DOUBAO_API_KEY` 时）
- 在未配置 Doubao Key 时返回**模拟计划**方便开发（不会调用外网）
- 基本安全中间件：Helmet、CORS、简单速率限制、日志

## 快速开始（Windows PowerShell）

1. 进入目录并安装依赖：

```powershell
cd doubao-proxy
npm install
```

2. 复制 `.env.example` 为 `.env` 并编辑：

```powershell
copy .env.example .env
# 编辑 .env，设置 DOUBAO_API_BASE 与 DOUBAO_API_KEY（生产环境中请妥善保管）
notepad .env
```

3. 启动服务：

```powershell
npm start
# 或者 (开发模式)
npm run dev
```

4. 测试（无 key 的情况下将返回模拟计划）：

```powershell
curl -X POST http://localhost:3000/v1/generate_study_plan -H "Content-Type: application/json" -d "{\"areas\":[\"听力\",\"阅读\"],\"dailyMinutes\":60,\"daysPerWeek\":5}"
```

## 运行测试

此项目包含基础的 Jest 测试，用于验证代理的主要行为（参数校验、模拟返回、与 Doubao 的转发）。

在 `doubao-proxy` 目录下运行：

```powershell
npm install
npm test
```

> 注意：如果本地没有 Node.js，你也可以在 GitHub Actions 上查看测试运行（CI 在 push / PR 时会触发）。

5. Android 客户端配置：
- 在 App 的 `设置 -> 智能助手（豆包）` 中把 `API Base URL` 设置为 `http://10.0.2.2:3000`（Android 模拟器）或 `http://<你的局域网 IP>:3000`（真机调试）。

## 推荐生产实践（非示例）
- 使用 TLS（放在 HTTPS 反代后面）
- 更严格的速率限制 / 认证（例如 bearer token）
- 日志分级与审计，错误监控
- 认证和访问控制以避免滥用

欢迎告诉我是否要把此代理部署到某个云（比如 Azure/AWS）并帮你写部署脚本/示例。