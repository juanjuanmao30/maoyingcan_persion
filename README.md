# MyBigHomeWork (Android Course Project)

本仓库为安卓课程示例项目，包含学习计划/错题本/翻译等多个功能模块。

## 本地开发：豆包智能生成计划

我们提供一个本地后端代理 `doubao-proxy/`，用于把“智能生成学习计划”的请求安全地转发到豆包（Doubao）的 API，或在未配置时返回模拟计划，便于本地开发和演示。

- 在 Android 模拟器上测试：在 App 的 **设置 -> 智能助手（豆包） -> API Base URL** 中填写 `http://10.0.2.2:3000`，并启动 `doubao-proxy`（`npm install` + `npm start`）。
- 在真机上测试：使用你电脑在局域网的本机 IP，比如 `http://192.168.1.10:3000`，并确保手机与电脑在同一网络。

## 运行后端代理（快速）

```powershell
cd doubao-proxy
npm install
copy .env.example .env
notepad .env  # 可选: 填写 DOUBAO_API_BASE / DOUBAO_API_KEY
npm start
```

## 运行代理测试

```powershell
cd doubao-proxy
npm install
npm test
```

---
如果你需要我把 `doubao-proxy` 部署到某个云平台或添加客户端自动化测试（Robolectric 或 instrumented tests），告诉我你的选择，我会继续把任务推进到完成。