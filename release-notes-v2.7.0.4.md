# Osmium v2.7.0.4

versionCode 984 · 通用 APK / Universal APK (arm64-v8a, armeabi-v7a, x86, x86_64)

## 更新内容

- 修复：自动备份完成后，状态记录不再同时显示“成功”和“未完成”。
- 优化：弹窗卡片的圆角与选项文字对齐，选项统一左对齐。
- 调整：移除加密备份档位的运行内存限制，并在安全级别页增加内存风险提示。
- 优化：自定义账户图标与图标包导入使用 Android 原生文件选择器，并支持 SVG 图标文件。

## Changes

- Fixed: after a completed automatic backup, the status area no longer shows both a success and an unfinished entry.
- Improved: popup dialog cards now use smaller corners and left-aligned option text.
- Changed: encryption levels for backups are no longer limited by runtime memory; the Security level page shows a memory-risk notice.
- Improved: custom account icons and icon-pack import use Android's native file picker and accept SVG icon files.

APK: `osmium-2.7.0.4.apk` · SHA-256: see the attached `SHA256SUMS.txt`.

Signing certificate SHA-256: `B65BB0131CAA22C45D99EA4E2C3E99B3980EAE0DC5647190F41A2878E6D88412`.
