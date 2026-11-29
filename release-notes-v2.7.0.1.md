# Osmium v2.7.0.1

versionCode 981 · 通用 APK / Universal APK (arm64-v8a, armeabi-v7a, x86, x86_64)

## 更新内容

- 新增:设置 → 外观 → 图标 可同时启用多个 Aegis 格式图标包，合并浏览或单独查看；同名图标包和同名图标会标出来源。
- 新增:从相册选择账户图标后可缩放、裁剪；Aegis JSON 导入导出可保留受支持的账户图标。
- 新增:导出到其它验证器新增「加密导出」，可把选中账户写成带口令的 `.osmium` 文件，供实现该公开格式的其它验证器读取；Osmium 本身不导入此格式。
- 变更:用户协议与隐私政策改为按安装版本读取，每个版本请求 osmium.im 上属于自己的副本。

## Changes

- New: Settings → Appearance → Icons can enable several Aegis-format icon packs at once and browse them together or one by one; packs and icons with the same name show their source.
- New: zoom and crop a gallery image before using it as an account icon; supported account icons survive Aegis JSON import and export.
- New: Export to another authenticator gained Encrypted export, which writes selected accounts to a password-protected `.osmium` file for other authenticators that implement the public format; Osmium itself does not import this format.
- Changed: the Terms of Use and Privacy Policy are now read per installed version, each build requesting the copy published for it on osmium.im.

APK: `osmium-2.7.0.1.apk` · SHA-256: see the attached `SHA256SUMS.txt`.

Signing certificate SHA-256: `B65BB0131CAA22C45D99EA4E2C3E99B3980EAE0DC5647190F41A2878E6D88412`.
