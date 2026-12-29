# DeviceSnap

[![Latest release](https://img.shields.io/github/v/release/gdutxiaoxu/DeviceSnap?color=2563eb)](https://github.com/gdutxiaoxu/DeviceSnap/releases/latest)
[![ZIP downloads](https://img.shields.io/github/downloads/gdutxiaoxu/DeviceSnap/total?label=GitHub%20downloads)](https://github.com/gdutxiaoxu/DeviceSnap/releases)
![macOS](https://img.shields.io/badge/macOS-IntelliJ%20Platform%20253%2B-333333)

**[Install from JetBrains Marketplace](https://plugins.jetbrains.com/plugin/37787-devicesnap)** · [Download offline ZIP](https://github.com/gdutxiaoxu/DeviceSnap/releases/latest)

[简体中文](README_ZH.md) · [0.2.0 tests](docs/testing-0.2.0.md) · [Release checklist](docs/marketplace.md) · [Changelog](CHANGELOG.md)

Capture screenshots and record Android, HarmonyOS and iOS screens from IntelliJ IDEA or Android Studio on macOS. Pick a connected device, capture its screen and review the result without leaving the editor.

- Dock on the right for portrait screenshots or at the bottom for landscape video.
- Set separate image and video folders, copy screenshots and browse the last 100 captures.
- Zoom and pan images, seek through recordings or open media in a separate window.

![Video preview and recent captures in the bottom dock with sample data](docs/marketplace/bottom.png)

## Installation

**Upgrading from 0.1.x** Stop recording and note your folders and shortcuts. Uninstall Device Capture or DeviceSnap (`dev.local.devicecapture`) and restart if requested before installing `io.github.gdutxiaoxu.devicesnap`. Do not run both. The action IDs and `deviceCapture.xml` storage are shared. Keep the file to reuse existing settings. Old default paths may have been omitted. To keep them, reselect Pictures/DeviceCapture and Movies/DeviceCapture in Settings. Verify folders, clipboard preferences and key bindings after migration. Saved media is not moved.

Tested on macOS with IntelliJ IDEA 2025.3.3 and Android Studio 2025.3.4.

In IntelliJ IDEA or Android Studio, open **Settings → Plugins → Marketplace**. Search for **DeviceSnap** by **JunXu** and click **Install**. Restart if prompted, then go to step 2.

For offline installation, download **DeviceSnap-0.2.0.zip** under **Assets** on [GitHub Releases](https://github.com/gdutxiaoxu/DeviceSnap/releases/latest). Skip the auto-generated source archives. To verify the ZIP, download `SHA256SUMS.txt` to the same folder and run `shasum -a 256 -c SHA256SUMS.txt`.

1. For offline installation only, open **Settings → Plugins → ⚙ → Install Plugin from Disk** and select the downloaded plugin ZIP without extracting it.
2. Open **View → Tool Windows → DeviceSnap**. Controls follow the IDE language, with English and Simplified Chinese labels.
3. Pick a device. Use **Screenshot** for a screenshot or **Record** to start and stop a recording. Keep the project open and the device connected until saving finishes.

## Device tools

| Target | Requirements |
| --- | --- |
| Android | Android SDK Platform Tools with USB debugging authorized. Multiple ADB ports are supported. |
| HarmonyOS | DevEco Studio HDC. Emulators use JPEG sampling and FFmpeg encoding. Physical device recording still needs hardware validation. |
| iPhone | Pair in Xcode, enable Developer Mode and unlock the phone. Requires Xcode with `devicectl device capture`. If native screenshots are explicitly unsupported, DeviceSnap extracts a frame from a temporary 0.4-second recording. |
| iOS Simulator | Boot a simulator using Xcode. DeviceSnap uses `simctl`. |

Install FFmpeg and ffprobe for video thumbnails and silent playback. FFmpeg is also required for HarmonyOS emulator recording and iPhone frame extraction. Set tool paths in the gear menu if needed.

Media stays local. New installs start with clipboard copying off. Settings can clear history and locate executables. A successful path check does not verify device permissions or SDK capabilities. The history limit only affects the index. It never deletes saved media.

## Development

Use an IntelliJ Platform 253 distribution with its bundled Kotlin compiler and JBR. Tested with IntelliJ IDEA 2025.3.3 and Android Studio 2025.3.4.

```sh
git clone https://github.com/gdutxiaoxu/DeviceSnap.git
cd DeviceSnap
./build.sh
```

If auto-detection picks the wrong IDE, set `IDE_HOME` to its Contents directory, for example `export IDE_HOME="/Applications/IntelliJ IDEA.app/Contents"`.

Run `./build.sh test` with Python 3 and FFmpeg installed to run protocol tests and enumerate devices. Run `./sandbox.sh` after building to open a sample project with isolated IDE settings. Keep the entire `build/` directory private. Only the plugin ZIP is intended for installation.

Maintainers can follow the [release guide](docs/releasing.md) to test the package and prepare a GitHub draft.

## License and support

DeviceSnap by gdutxiaoxu · https://github.com/gdutxiaoxu/DeviceSnap

[Source-Available License v1.0 and EULA](LICENSE) · [Chinese translation](LICENSE_ZH.md) · [Commercial permissions](COMMERCIAL_LICENSE.md) · [Privacy](PRIVACY.md)

Use is free for personal work and internal business development, including paid client projects. Keep attribution, the original repository URL, [NOTICE](NOTICE) and LICENSE in forks and redistributions. Commercial exploitation of the plugin or derivatives requires prior written permission. Captured media requires no DeviceSnap attribution.

Use [Issues](https://github.com/gdutxiaoxu/DeviceSnap/issues) for redacted reports or email gdutxiaoxu@163.com privately. Do not post device identifiers, credentials or sensitive screenshots.
