# DeviceSnap releases / 版本发布

On macOS, use the [build prerequisites](../README.md#development), GitHub CLI signed in with write access, and GitHub SSH access for pushing tags. Use a new version for each release.

1. Update the version in plugin.xml and add a dated bilingual section such as `## 0.2.1 (YYYY-MM-DD)` to CHANGELOG.md. Update the ZIP name in both READMEs. Commit on main.
2. Run `./scripts/release.sh 0.2.1 --check` for a local build, protocol tests, package validation and SHA-256 check. No devices are passed to the tests.
3. Push main. Run `./scripts/release.sh 0.2.1` to repeat validation, push the public tag and create a **draft** with the ZIP, SHA256SUMS.txt and changelog notes.
4. Review the draft, installation steps and limitations. Publish it on GitHub and submit the same ZIP from the printed workspace to Marketplace. Never upload the whole workspace. If creation fails after tag push, inspect the tag and drafts before resuming. Do not move a published tag.

## 中文步骤

在 macOS 上准备好[构建环境](../README_ZH.md#构建与验证)、有写权限的 GitHub CLI 登录和 GitHub SSH 推送权限。以下以新版本 0.2.1 为例。

1. 修改 plugin.xml 版本号和两份 README 的文件名。在 CHANGELOG.md 加入带日期的版本标题和双语说明，提交到 main。
2. 运行 `./scripts/release.sh 0.2.1 --check`。脚本从提交内容独立构建，执行协议测试、安装包检查和 SHA-256 校验，不会推送或调用真机截图录屏。
3. 推送 main 后运行 `./scripts/release.sh 0.2.1`。验证通过后会推送公开标签，并创建含安装包、校验文件和更新说明的 GitHub 草稿。
4. 检查安装指引和限制后手动发布，将打印路径中的同一份 ZIP 提交 Marketplace。不要上传整个工作目录。若标签推送后中断，先检查远端标签和草稿，保留已发布标签指向的提交。
