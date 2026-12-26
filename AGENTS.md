# DeviceSnap

- Build with `./build.sh` on macOS. Set `IDE_HOME` to the IDE Contents directory when needed.
- Run `./build.sh test` for protocol checks. Passing device IDs also captures screens and can open Settings on the target. Use only designated test devices.
- Use `./sandbox.sh` for IDE validation. Check both right and bottom docking after UI changes.
- Preserve plugin and action IDs and settings storage across upgrades.
- Keep device identifiers, captures, logs, IDE configuration and build outputs out of Git. Distinguish simulator, physical device and fixture results in test notes.
