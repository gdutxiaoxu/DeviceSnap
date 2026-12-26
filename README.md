# DeviceSnap

[简体中文](README_ZH.md) · [Test notes](docs/testing.md) · [Changelog](CHANGELOG.md)

Capture screenshots and record Android, HarmonyOS and iOS screens from IntelliJ IDEA or Android Studio on macOS. Pick a connected device, capture its screen and review the result without leaving the editor.

- Dock on the right for portrait screenshots or at the bottom for landscape video.
- Set separate image and video folders, copy screenshots and browse the last 100 captures.
- Zoom and pan images, seek through recordings or open media in a separate window.

## Build and install

Use an IntelliJ Platform 253 distribution with its bundled Kotlin compiler and JBR. Tested with IntelliJ IDEA 2025.3.3 and Android Studio 2025.3.4.

```sh
git clone https://github.com/gdutxiaoxu/DeviceSnap.git
cd DeviceSnap
./build.sh
```

If auto-detection picks the wrong IDE, set `IDE_HOME` to its Contents directory, for example `export IDE_HOME="/Applications/IntelliJ IDEA.app/Contents"`.

1. Open **Settings → Plugins → ⚙ → Install Plugin from Disk** and select `build/DeviceSnap-0.1.1.zip` without extracting it.
2. Open **View → Tool Windows → DeviceSnap**. The current interface uses Chinese labels.
3. Pick a device. Use **截图** for a screenshot or **录屏** to start and stop a recording. Keep the project open and the device connected until saving finishes.

## Device tools

| Target | Requirements |
| --- | --- |
| Android | Android SDK Platform Tools with USB debugging authorized. Multiple ADB ports are supported. |
| HarmonyOS | DevEco Studio HDC. Emulators use JPEG sampling and FFmpeg encoding. Physical device recording still needs hardware validation. |
| iPhone | Pair in Xcode, enable Developer Mode and unlock the phone. Requires Xcode with `devicectl device capture`. If native screenshots are explicitly unsupported, DeviceSnap extracts a frame from a temporary 0.4-second recording. |
| iOS Simulator | Boot a simulator using Xcode. DeviceSnap uses `simctl`. |

Install FFmpeg and ffprobe for video thumbnails and silent playback. FFmpeg is also required for HarmonyOS emulator recording and iPhone frame extraction. Set tool paths in the gear menu if needed.

Media stays local. Screenshots are copied to the clipboard by default. Turn this off in settings for sensitive screens. The history limit only affects the index. It never deletes saved media.

## Development

Run `./build.sh test` with Python 3 and FFmpeg installed to run protocol tests and enumerate devices. Run `./sandbox.sh` after building to open a sample project with isolated IDE settings. Keep the entire `build/` directory private. Only the plugin ZIP is intended for installation.
