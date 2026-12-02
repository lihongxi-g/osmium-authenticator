# Osmium v2.7.0.2

versionCode 982 · 通用 APK / Universal APK (arm64-v8a, armeabi-v7a, x86, x86_64)

## 更新内容

- 修复:添加或编辑账户图标时改为打开系统文件选择器，可从任意文件管理器选择图片，包括媒体选择器不显示的 SVG 文件。
- 修复:加密备份的强度档位改为按应用实际可用的堆内存判断，与打开备份时的检查一致；此前按手机标称内存换算，8 GB 手机只能选到中档。

## Changes

- Fixed: adding or editing an account icon now opens the system file picker, so images can come from any file manager, including SVG files the media picker does not list.
- Fixed: encrypted-backup strength is now gated by the app's actual heap budget, matching the check used when opening a backup; it was previously derived from nominal RAM, which capped 8 GB phones at Medium.

APK: `osmium-2.7.0.2.apk` · SHA-256: see the attached `SHA256SUMS.txt`.

Signing certificate SHA-256: `B65BB0131CAA22C45D99EA4E2C3E99B3980EAE0DC5647190F41A2878E6D88412`.
