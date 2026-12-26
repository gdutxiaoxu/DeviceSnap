# DeviceSnap 0.2.0 上架准备

本页记录提交资料和发布前检查项。实际发布状态以 JetBrains Marketplace 为准。

## 表单资料

| 字段 | 建议填写 |
| --- | --- |
| Name / ID | DeviceSnap / `io.github.gdutxiaoxu.devicesnap` |
| Vendor / support | gdutxiaoxu / gdutxiaoxu@163.com |
| Website | https://github.com/gdutxiaoxu/DeviceSnap |
| Issue tracker | https://github.com/gdutxiaoxu/DeviceSnap/issues |
| License | Custom · DeviceSnap Source-Available License v1.0，使用 [LICENSE](../LICENSE) 英文全文作为 Developer EULA |
| Privacy | https://github.com/gdutxiaoxu/DeviceSnap/blob/main/PRIVACY.md |
| Model | 拟选 Free，待平台确认下述分发条款。无账号、激活、购买、外部收款或付费功能 |
| Platform | macOS，IntelliJ Platform 253 起。重点支持 IntelliJ IDEA、Android Studio。无上限声明不代表所有后续版本都已测试 |
| Tags | 在实际可选项中优先选择 Android、iOS、Tools，简介中写明 HarmonyOS |
| Icon | [40 × 40 SVG](../src/main/resources/META-INF/pluginIcon.svg)，随 JAR 提供 |
| Package | `build/DeviceSnap-0.2.0.zip`，仅上传经验证的 ZIP，不上传整个 build 目录 |

### English listing

Capture screenshots and record Android, HarmonyOS and iOS screens without leaving your IDE on macOS. Choose a connected device or running simulator, save images and videos to separate folders, then inspect the result in the same tool window.

- Dock on the right for portrait screenshots or at the bottom for landscape video.
- Zoom and pan images, seek through silent video previews or open the original file in another app.
- Browse up to 100 recent items. Clear the list without deleting files. Clipboard copying is optional and off by default for new users.

Open **View → Tool Windows → DeviceSnap**. Install Android Platform Tools, DevEco Studio HDC or Xcode for your target. Use FFmpeg and ffprobe for video previews. Some iPhones need a short recording and FFmpeg to extract a screenshot. HarmonyOS emulators use low-rate sampling. Physical HarmonyOS recording is experimental.

Free for personal use and internal business projects. Commercial distribution of DeviceSnap or its derivatives requires prior written permission. See the Developer EULA. Uninstall previous local 0.1.x builds before installing.

### 中文简介

在 macOS 的 IntelliJ IDEA 或 Android Studio 里选择 Android、鸿蒙或 iOS 设备，截图、录屏并预览。竖屏截图可在右侧放大查看，横屏视频可切到底部拖动时间轴。图片和视频可以分别指定保存目录，最近 100 条记录可清空，原文件保留。

需要目标平台的 adb、hdc 或 Xcode。视频预览依赖 FFmpeg 和 ffprobe，内嵌播放静音。部分 iPhone 截图需短录屏取帧。鸿蒙模拟器采用低帧率采样，鸿蒙真机录屏仍待验证。个人和企业内部使用免费，商业化插件或其衍生作品前需书面授权。

### Screenshots

以下是 IDEA 沙箱中实际渲染的插件面板，使用独立设计的示例画面和模拟设备数据。建议首选前三张，后两张备选。上传前以表单限制为准。

1. [Inspect a portrait screenshot in the right dock](marketplace/portrait.png)
2. [Review landscape video alongside recent captures](marketplace/bottom.png)
3. [Switch between recordings and screenshots](marketplace/player.png)
4. [Collapse recent captures in the bottom dock](marketplace/collapsed.png)
5. [Keep the video controls in the side panel](marketplace/right.png)

## 送审前核对

1. 由发布者确认代码、图标和演示素材权属、雇佣关系及第三方贡献授权。未取得单独许可前不要对外另授贡献者代码。核对发布者法定身份、联系邮箱、公开信息及适用的交易者声明。
2. 请法律专业人士复核自拟协议，尤其是商业再分发、责任限制、终止、消费者权利及平台分发许可。核对 [EULA 要求](https://plugins.jetbrains.com/docs/marketplace/eula.html)、[开发者协议](https://www.jetbrains.com/legal/docs/plugins_site/developer-agreement/) 和[审核指南](https://plugins.jetbrains.com/docs/marketplace/jetbrains-marketplace-approval-guidelines.html)。不要将本许可标成 OSI 开源协议。
3. 向平台确认免费模式能否搭配单独的商业再分发授权。未经确认不添加收费链接、不对用户收费。下方只是咨询草稿。
4. 校验仓库、隐私与支持链接，核对名称、正式 ID 和 Vendor 归属。由发布者本人处理账号、协议和适用的身份声明。
5. 按[测试记录](testing-0.2.0.md)复测待发包。鸿蒙真机录屏未验证时保留明确限制。重新构建或签名后，重新校验最终文件并记录新哈希。任何密钥、令牌均不入库。
6. 首发使用默认公开渠道。上传后记录平台分配的插件编号与审核状态，等待审核通过并检查公开详情页后再宣布上架。
