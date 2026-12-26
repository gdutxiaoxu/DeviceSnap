# DeviceSnap 0.2.0 自测记录

2026-12-26，macOS arm64。本地未签名候选包 `DeviceSnap-0.2.0.zip`，SHA-256 为 `d749b2485e648b76b679a146449aa6a6b1cc393cf4deeae13a14e8ea3bb78130`。重新构建时 ZIP 时间戳可改变哈希。

## 最终安装包

使用 JetBrains Plugin Verifier 1.411 离线检查同一 ZIP。下表为静态兼容性结果，不能代替各 IDE 的实际使用验证。

| IDE | Build | Verdict |
| --- | --- | --- |
| IntelliJ IDEA 2025.3.3 | IU-253.31033.145 | Compatible |
| IntelliJ IDEA 2026.3.2 | IU-263.9005.84 | Compatible |
| Android Studio 2025.3.4 | AI-253.32098.37.2534.15232325 | Compatible |
| Android Studio 2026.2.3 | AI-262.10968.63.2623.17128235 | Compatible |
| WebStorm 2026.3.2 | WS-263.9005.87 | Compatible |

- 在 Kotlin 2.2.20 下使用 JVM 默认方法，去掉编译器为 ToolWindowFactory 生成的兼容桥接。五份最终报告均未再标记弃用或实验 API。
- 安装包仅含一个插件 JAR。已比对许可、声明、隐私、商业授权文档，并检查正式 ID、版本、图标、邮箱、88 个资源键与占位符。测试插件和设备媒体未打包。
- 英文 IDE 在中文系统上错误回退中文的问题已修复。中英文格式化、关闭自动复制的默认值、无效工具目录拒绝、HDC 下载失败重试、多 ADB 端口、iPhone 开发者模式以及模拟截图、录制和回放测试通过。
- IDEA 2025.3.3 使用独立配置及安全模式打开空工程。额外测试插件仅在沙箱加载，提供模拟命令与示例媒体，驱动真实面板选择设备、截图、开始和停止录屏、保存、预览、右侧与底部相互切换及折叠。另在界面手动触发播放，观察进度从 00:00 到 00:04，验证路径检测与清空历史。清空后预览为空，原 PNG 与 MP4 保留。[面板图](marketplace.md#screenshots)使用演示数据。
- Android Studio 2025.3.4 已从 Device Capture 0.1.0 迁移至最终包。先退出 IDE 并备份旧插件与配置，再显式保留旧版省略的默认保存目录。重启后原 4 条记录、顺序、所选设备、端口和剪贴板偏好一致，原文件摘要未变。未配置自定义快捷键，因此仅核对动作 ID。
- 在 Android Studio 面板验证 iOS 模拟器截图、录屏、独立预览切换、播放暂停及右侧和底部停靠。静止画面只产生 1 帧，界面显示 00:00。切换页面后输出 7.65 秒、123 帧的 H.264 视频。已安装的 JAR 另通过三端模拟器采集与完整解码测试。非 macOS 提示、真实剪贴板写入和长期录制尚未验证。

## 模拟器回归

本轮 0.2.0 在修复语言回退前运行，后续未改采集代码。使用专用模拟器执行真实平台命令，检查图片可读、MP4 结构、抽帧和时长，FFmpeg 全片解码通过。不同帧数为每秒取 6 帧、缩至宽 100 像素后按帧摘要去重的结果。

| 平台 | 截图 | H.264 时长 | 总帧 | 不同采样帧 |
| --- | --- | --- | --- | --- |
| Android Pixel 10 | 1080 × 2424 PNG | 3.53 s | 69 | 8 |
| HarmonyOS API 20 | 1320 × 2232 JPEG | 4.30 s | 43 | 23 |
| iOS 模拟器 iPhone 16 | 1179 × 2556 PNG | 3.85 s | 182 | 21 |

本轮未操作真机。[历史验证](testing.md)包含 Android 和 iPhone 真机结果。鸿蒙真机录屏仅覆盖模拟命令，模拟器使用独立的低帧率方案。

## 本地复测

在仓库根目录执行。构建需 IntelliJ Platform 253 的 JBR 和 Kotlin 2.2 编译器，测试还需 Python 3、FFmpeg 和 ffprobe。使用[官方 Plugin Verifier](https://plugins.jetbrains.com/docs/intellij/verifying-plugin-compatibility.html) 的独立 CLI JAR。

```bash
./build.sh test
python3 scripts/check-package.py
export VERIFIER_JAR="/absolute/path/to/verifier.jar"
./scripts/verify.sh "/Applications/IntelliJ IDEA.app/Contents" "/Applications/Android Studio.app/Contents"
./sandbox.sh
```

验证脚本要求 IDE 的绝对路径，省略参数时使用构建 IDE。离线运行，报告在 build 下。test 无参数会列举设备，不采集画面。追加专用测试设备 ID 才会截图、录屏及切换设置页面。请勿分享完整 build 目录。
