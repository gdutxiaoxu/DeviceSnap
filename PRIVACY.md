# DeviceSnap privacy notice / 隐私说明

Version 0.2.0 · gdutxiaoxu · gdutxiaoxu@163.com

DeviceSnap has no account, analytics, advertising, remote crash reporting or developer upload endpoint. Opening its tool window runs local device discovery. Visible active windows periodically refresh. Local tools may contact devices over USB or a configured network and may start their own background services. The IDE, Marketplace, operating system, cloud-synced folders and external tools have independent data practices.

- Device names, identifiers, connection state, ADB ports and SDK paths are used to select and operate a target. Local IDE settings in options/deviceCapture.xml can include the selected device key, tool and output paths, preferences and up to 100 recent paths, device labels, timestamps and durations. This application-level index is shared across projects in the IDE profile. Settings roaming is disabled.
- PNG and MP4 files stay in the folders you choose until you remove them. Recent media can reopen when the window opens. Settings → Clear recent history → OK clears the index, not media, device selection or the clipboard. Close other project windows first to remove existing views. To reset settings with the IDE closed, move deviceCapture.xml out of its options directory. Uninstalling alone may leave settings and media.
- adb, hdc, xcrun, FFmpeg and ffprobe may process screen content, paths and identifiers. Recording can create device downloads or media library entries. Previews and iPhone screenshot fallback can create local temporary frames or short videos. Logs, partial files and remote copies can remain after interruptions or failures. Check both devices before sharing them.
- Automatic image copying defaults to off on fresh installs. Explicit copy actions or enabling it put images or paths on the OS clipboard, possibly visible to other apps, clipboard managers or synced devices. Opening a file externally passes it to its associated app.
- Only capture authorized screens. Inspect files and redact identifiers before voluntarily reporting issues via GitHub or email. Public issues are visible to others. Contact the address above for privacy questions about support correspondence.

## 中文

插件不设账号、统计、广告、远程崩溃上报或开发者上传接口。打开工具窗口即通过本地命令发现设备，窗口可见且 IDE 活跃时定期刷新。工具可能通过 USB 或已配置网络连接设备并启动后台服务。IDE、Marketplace、系统、同步目录和外部工具各有独立的数据处理规则。

- 设备名称、标识、连接状态、ADB 端口及工具路径用于选择和操作设备。IDE 配置目录下的 options/deviceCapture.xml 可保存所选设备标识、工具和输出路径、偏好及最近 100 条记录的路径、设备名、时间和时长。同一 IDE 配置的各项目共享索引，已关闭设置漫游。
- PNG、MP4 保留至自行删除。打开窗口可能重新显示最近画面。建议先关闭其他项目窗口，在插件设置勾选清空最近记录并确定。该操作保留文件、所选设备和剪贴板。要重置全部配置，请退出 IDE 后移出上述配置文件。卸载插件可能保留配置和媒体。
- adb、hdc、xcrun、FFmpeg、ffprobe 可能处理画面、路径和设备标识。设备下载目录或媒体库可能有录屏。预览与 iPhone 截图兼容模式可能产生临时帧或短视频。中断或失败后可能残留日志、部分文件和设备副本。分享前请检查两端。
- 新安装默认关闭自动复制。手动复制或开启自动复制可能让其他应用、剪贴板管理器或同步设备读到图片或路径。系统打开会将文件交给关联应用。
- 只采集有权操作的画面。自愿通过 GitHub 或邮件反馈前请脱敏，公开 Issue 他人可见。有关支持通信的隐私问题请联系上方邮箱。
