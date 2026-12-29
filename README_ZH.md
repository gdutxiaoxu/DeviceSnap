# DeviceSnap

[![Latest release](https://img.shields.io/github/v/release/gdutxiaoxu/DeviceSnap?color=2563eb)](https://github.com/gdutxiaoxu/DeviceSnap/releases/latest)
[![ZIP downloads](https://img.shields.io/github/downloads/gdutxiaoxu/DeviceSnap/total?label=GitHub%20downloads)](https://github.com/gdutxiaoxu/DeviceSnap/releases)
![macOS](https://img.shields.io/badge/macOS-IntelliJ%20Platform%20253%2B-333333)

**[在 JetBrains Marketplace 安装](https://plugins.jetbrains.com/plugin/37787-devicesnap)** · [GitHub 离线下载](https://github.com/gdutxiaoxu/DeviceSnap/releases/latest)

[English](README.md) · [0.2.0 自测](docs/testing-0.2.0.md) · [上架准备](docs/marketplace.md) · [更新日志](CHANGELOG.md)

在 IntelliJ IDEA 或 Android Studio 中选择 Android、鸿蒙或 iOS 设备，直接截图、录屏和预览。当前支持 macOS。针对 IntelliJ 平台 253 编译，验证环境为 IntelliJ IDEA 2025.3.3、Android Studio 2025.3.4。通过外部 SDK 操作设备，无需修改被测项目。

**从 0.1.x 升级** 请停止录屏，记下目录和快捷键，在插件管理中卸载旧 Device Capture 或 DeviceSnap（`dev.local.devicecapture`），按提示重启后再安装新版（`io.github.gdutxiaoxu.devicesnap`）。两者共用动作 ID 和配置文件，不能并装。保留 `deviceCapture.xml` 时可复用已有配置。旧版默认目录可能未写入文件，如需沿用，请在设置里重新选择 Pictures/DeviceCapture 和 Movies/DeviceCapture。安装后请复核目录、自动复制和快捷键。插件不移动旧文件。

![在底部预览录屏及近期文件，画面为演示数据](docs/marketplace/bottom.png)

## 使用

在 IntelliJ IDEA 或 Android Studio 中打开 **Settings → Plugins → Marketplace**，搜索 **DeviceSnap**（发布者 **JunXu**），点击 **Install**。按提示重启后，直接从第 2 步开始使用。

**离线安装**　从 [GitHub Releases](https://github.com/gdutxiaoxu/DeviceSnap/releases/latest) 的 Assets 下载 `DeviceSnap-0.2.0.zip`，无需解压。请避开 GitHub 自动生成的 Source code 压缩包。如需校验，把 `SHA256SUMS.txt` 下载到同一目录，运行 `shasum -a 256 -c SHA256SUMS.txt`。

1. 仅离线安装时，在 IDE 的 Settings → Plugins → 齿轮 → Install Plugin from Disk 选择下载的插件 ZIP，按 IDE 提示重新加载。
2. 打开 View → Tool Windows → DeviceSnap。选择目标设备。若列表不完整，在齿轮里检查工具路径，多个 ADB 端口用英文逗号分隔。
3. 点击文件夹或齿轮设置截图、录屏各自的本地绝对路径。默认在用户目录 Pictures/DeviceSnap 和 Movies/DeviceSnap。新安装默认关闭自动复制。设置中可检测工具路径、清空记录并保留文件。路径检测只检查可执行文件，设备授权和 SDK 能力请另行确认。
4. 点击截图保存原图。点击录屏启动，再次点击停止。等待视频封装和下载完成后再断开。设备自动停止时插件会尝试保存。下载失败先恢复连接再重试，手动结束重试前确认手机已停止录屏。
5. 用标题栏切换按钮或原生停靠菜单切换右侧和底部。布局随可用尺寸变化。双击预览进入独立窗口，图片支持滚轮缩放和拖动，视频支持播放、暂停、跳转。最近记录最多保存 100 条索引，移出记录不会删除文件。
6. 在 Keymap 查找 DeviceSnap 为截图和录屏配置快捷键。首次使用先打开面板并等待扫描完成。

## 依赖与限制

- Android 使用已授权的 adb，录屏时长、旋转和音频取决于设备的 screenrecord。使用本次进程 PID 和唯一文件名校验停止目标。
- iOS 模拟器使用 simctl。真机请先在 Xcode Device Hub 配对、在手机开启开发者模式并解锁。使用 Xcode 的 devicectl device capture。原生截图明确返回不支持时，使用 0.4 秒短录屏和 FFmpeg 取首帧，画面有视频压缩，短片自动清理。此模式不能在该设备录制中同时截图。已用 Xcode 27.3 和 iPhone 13（iOS 26.2.1）验证。
- HarmonyOS 使用 hdc。真机使用华为系统录屏服务及 mediatool 导出，需解锁，保留相册源文件。请勿同时手动启停系统录屏。真机尚待验证。识别到 const.product.model 为 emulator 时，改用 HDC 连续截图与本机 FFmpeg 编码，输出 10 fps 无声 MP4，实际刷新率受传输速度限制。
- 内嵌视频预览和缩略图需要 ffmpeg 与 ffprobe。预览为静音 20 fps，不改变原始文件。可用系统打开按钮播放原片。设备长时间静止时，录制时长可能短于计时器，只有一帧时展示首帧。
- 录制中请保持项目打开。关闭项目会尝试收尾，强退 IDE 或断开设备可能导致文件未封装。图片、视频和历史记录均在本地。

## 构建与验证

在 macOS 使用 IDE 分发包中的 JBR、Kotlin 编译器和 IntelliJ SDK，无需下载 Gradle 依赖。自动查找 Android Studio 和 IntelliJ IDEA。可设置 IDE_HOME 指向其他 IDEA 安装的 Contents，必要时设置 JAVA_HOME、KOTLINC。

```sh
./build.sh
./build.sh test
./sandbox.sh
```

测试需要 Python 3、FFmpeg 和 ffprobe。test 会验证 HDC、devicectl 录屏参数、失败重试、ADB 多端口、预览抽帧，并列出在线设备。若在 test 后追加明确的设备 ID，将真实截图录屏，切换系统设置页面以产生动态画面，并用 FFmpeg 检查文件。仅对专用测试设备使用。生成内容位于 build 下，勿分享包含设备画面的整个目录。sandbox.sh 用独立配置运行指定 IDE，构建产物和测试数据不会打进安装包。

## 版本发布

维护者可按[发布流程](docs/releasing.md)验证安装包并生成 GitHub Release 草稿。

## 许可和支持

DeviceSnap by gdutxiaoxu · https://github.com/gdutxiaoxu/DeviceSnap

本项目采用[源码可见许可 v1.0](LICENSE_ZH.md)（[英文协议及 EULA](LICENSE)）。个人、企业内部、商业项目开发测试均可免费使用。分叉和再分发须保留 [NOTICE](NOTICE)、协议、原作者及完整原仓库地址。商业化插件本身或衍生作品须事先取得[书面授权](COMMERCIAL_LICENSE.md)。使用插件生成的截图和录屏无须标注 DeviceSnap。

请先阅读[隐私说明](PRIVACY.md)。问题请提交至 [Issues](https://github.com/gdutxiaoxu/DeviceSnap/issues)，授权和私密反馈请联系 gdutxiaoxu@163.com。请勿上传未脱敏的设备画面、标识和日志。
