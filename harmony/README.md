# HarmonyOS 端（DevEco）最小落地

目标：同一份大作业同时交付 **Android(APK)** + **HarmonyOS(HAP)**。

> 说明：DevEco Studio 5.x 只能打开 HarmonyOS/OpenHarmony 工程（HAP/ArkTS），不能直接打开 Android Gradle 工程。

## 1. 在 DevEco 新建工程（必须做）
1) 打开 DevEco Studio → `Create Project`
2) 选择 **Application (Stage)** 的最简单模板（如 Empty Ability / Empty ArkTS）
3) 语言选择 **ArkTS**
4) Project Location 选择到本仓库：`.../MyBigHomeWork/harmony/YourHarmonyProject`

新建完成后，你会得到一个标准的 HarmonyOS 工程目录（包含 `entry/` 等）。

## 2. 复制本仓库提供的页面/网络代码
把本仓库的 `harmony/dropin/` 下同路径文件复制到你刚建好的工程里（覆盖同名文件即可）：

- `harmony/dropin/entry/src/main/ets/pages/Index.ets`
- `harmony/dropin/entry/src/main/ets/common/AgentApi.ets`

## 3. 开启网络权限（很重要）
在你的 Harmony 工程里编辑：`entry/src/main/module.json5`，确保有网络权限：

```json5
{
  "module": {
    "requestPermissions": [
      {
        "name": "ohos.permission.INTERNET"
      }
    ]
  }
}
```

（如果你要真机调试，还需要按设备/系统提示开启相关权限。）

## 4. 运行验证
- 在 DevEco 直接 Run 到模拟器/真机。
- 页面里填入后端地址（例如：`http://10.0.2.2:3000` 或你的局域网 IP + 端口）
- 输入内容 → 点击发送 → 应该能看到 `/v1/agent/chat` 的返回。

## 5. 双端复用建议
- 两端都调用同一个后端：`doubao-proxy` 的 `/v1/agent/chat`
- 保持请求/响应 JSON 字段一致（userId/sessionId/message/intent/writing）

