# Osmium

Osmium 是一款隐私优先的 Android TOTP/HOTP 验证器。本项目基于 GNU GPL v3 或更高版本发布。验证码在设备本地计算；账户数据使用 Android Keystore 中的不可导出密钥加密后才落盘。应用无需注册账号、不收集遥测。

> **公开格式**：加密导出文件（`.osmium`，v1）已写成公开规范，任何项目都可以自行实现读取——[格式规范](docs/osmium-migration-format.md) · [离线解码器](scripts/osmium_transfer.py) · [测试样本](app/src/test/resources/migration-v1.osmium)（口令 `测试迁移🔐`）。

应用在你打开「设置 → 关于 → 用户协议 / 隐私政策」时才从官网 osmium.im 获取与当前安装版本对应的文本（不发送任何用户数据）；除此之外，网络功能均为可选：用户配置的 WebDAV 备份、GitHub 更新检查（正式版与预览版各一个开关；在每个版本首次打开的欢迎页上询问一次，那里正式版开关预先勾选、预览版不勾选，之后随时可在设置中更改），以及用户主动发起的两台设备局域网快捷传输。点击 GitHub、验证实验室等外部链接时，流量由系统浏览器或其他应用处理。

## 功能

- **TOTP 与 HOTP**——支持 SHA-1 / SHA-256 / SHA-512，6 位或 8 位，周期 1–600 秒
- **Google 验证器迁移**——扫描 Google Authenticator 的「转移账户」二维码，批量导入受支持的账户
- **从其他验证器导入**——通过「设置 → 数据」迁移：Google Authenticator 转移二维码，或 Aegis、2FAS、Raivo OTP、andOTP、FreeOTP/FreeOTP+、Stratum/Authenticator Pro、Proton Authenticator、Bitwarden（JSON 或 CSV）的明文导出文件，也支持任意 otpauth 链接清单（Ente Auth、Google Auth URI 导出）与带 otpauth 链接的 CSV（KeePassXC、1Password、Dashlane）；自动识别格式，逐条预览勾选后再合并导入；不支持的条目会列出原因，不会被静默丢弃
- **导出到其它验证器**——迁移出口，两种形式：**直接以二维码形式导出到 Google Authenticator**（`otpauth-migration`，每张码 10 个账户，超出可分页，格式无法承载的条目会提前列出），或导出为文件——otpauth 链接清单（.txt）、Aegis 明文保险库（.json）、KeePassXC CSV（.csv）。文件本身即明文，页面会明确提示，且必须先通过身份验证才会生成
- **加密导出**——把选中的账户写成带口令的 `.osmium` 文件，供实现了[公开格式](docs/osmium-migration-format.md)的其它验证器读取；恢复回 Osmium 请用加密备份，而不是这个文件
- **外观集中在一页**——设置 → 外观汇总主题、字体、字体大小、震动、排序、标签与语言。顶栏高斯模糊在 Android 12 及以上默认开启，可在外观中关闭；未使用动态取色时采用蓝灰配色。
- **界面字体**——可选系统默认或 **Literata**，用它自己的字体渲染预览；另有**字重滑轴**，每一档都对应一个真实的内置字体文件（Literata 400–900），调到哪一档就一定粗到哪一档。验证码刻意保持等宽。内置字体不含汉字：中文界面一律使用系统字体，字体页会直接说明这一点（并提供跳转语言设置的入口），而不是给你一堆调了也没用的选项
- **字体大小**——主开关 + 80–200% 滑轴，叠加在系统字体缩放之上，拖动即可实时预览，并设上限以保证 PIN 键盘与账户卡片不被撑破
- **震动反馈**——主开关 + 0–100% 强度滑轴。每次点击都会给出触感（按钮、开关、设置行、PIN 键盘），滚动、拖动与侧滑返回不震。振动由应用自行驱动，因此即使系统触感反馈关闭也能生效
- **加密备份**——导出为密码保护的加密文件，可在安装兼容版本 Osmium 的设备上恢复。密钥派生可用 PBKDF2-HMAC-SHA256（12 万次），也可在「设置 → 安全 → 安全级别」中按功能改用 Argon2id（RFC 9106 参数）；所选档位及其参数会写进备份文件，恢复时与本机设置无关
- **WebDAV 备份**——将加密备份上传到用户自行配置的 WebDAV 服务器（NAS、电脑或另一部手机）并从中恢复；服务器只接收密文。使用自签名证书的服务器同样可用：应用会显示该证书的 SHA-256 指纹，你确认后只接受这一张证书。备份密码可以记住（以设备 Keystore 加密存储），之后点「立即备份」不再每次询问
- **局域网快捷传输**——两台设备连接同一 Wi‑Fi 后，通过 12 位配对码端到端加密传输账户（接收方显示二维码，发送方扫码即可配对，也可手输验证码），不经过云端；接收前可预览并选择账户
- **自动备份**——按计划备份到 WebDAV 或手机的 下载/Osmium 目录；可设置间隔、时间和保留数量
- **备份结果通知**——定时备份结束后通知结果：成功为静默通知（无声音、无横幅、无角标），失败或被跳过会提醒；锁屏只显示「后台任务完成」，时间与目标需解锁后查看；可随时关闭
- **权限页面**——设置中集中列出相机、通知、生物识别、局域网、存储（Android 9 及更低）与电池优化豁免的实时状态，可直接发起申请
- **从通知进入需验证**——点备份通知进入自动备份页面时要求指纹、锁屏密码或应用 PIN（默认开启，可关闭）；该页面可修改备份密码
- **欢迎页（每个版本一次）**——某个版本第一次打开时会致谢并列出官网、Telegram、GitHub、F-Droid 入口，同时就地询问是否检查更新，不用再翻到设置里找；不确认就不会发出任何请求
- **更新检查**——可选查询两个相互独立的来源：GitHub Releases API 与官网 osmium.im 上的公开版本文件（正式版取 `release.json`，预览版取 `release-preview.json`），GitHub 被拦截时不会把正常网络误报成检查失败；只读取公开版本信息，分两个独立通道（正式版、或正式版+预览版），在欢迎页上询问一次，之后随时可在设置中更改，不发送账户或设备数据，也不会自动下载或安装
- **弹窗不再被误触关闭**——点到弹窗外面不会再关掉它，确认信息不会被手快抹掉，只有弹窗上的按钮才会关闭
- **Steam Guard**——手动添加 Steam 账户，生成 5 位字母数字验证码
- **隐藏验证码模式**——点一下圆点查看验证码，再点一下复制；6 秒后或切到后台时重新隐藏。该模式下不能编辑或分享
- **排序与搜索**——支持随机、字母、添加时间、复制次数排序，并可按账户名或服务商搜索
- **可选标签**——在 设置 → 外观 → 标签 中开启标签功能；可创建多标签、筛选账户，并使用调色盘或自定义 `#RRGGBB` 颜色。没有创建标签时，主页不会显示 `Uncategorized`
- **安全门禁**——应用先读取保存的「打开时验证」设置，再显示验证码或锁定页；需要验证时使用指纹、系统凭据或应用 PIN。可选自毁 PIN，默认禁止截屏
- **验证设置** —— 设置 → 安全 → 验证设置决定哪些操作仍需先验证身份：导出、明文导出、导入、局域网传输、WebDAV、自动备份。本页必须先验证身份才能进入，检测到 root 时不可用；开发者模式始终需要验证
- **预测式返回** —— 返回手势会预览过渡：当前页跟着手指移动，下面那页同时滑入。可在 设置 → 外观 中关闭
- **设备完整性检测（纯离线）**——三层证据链 + 硬件级 Key Attestation 证明（内嵌 Google 官方验证器），以 L0–L3 分级呈现，报告页逐项列出全部检查与证据；不联网、不上报。只装有 Root 管理器应用时按「提示」处理，不会判定 Root。检测到 Root 后，安全功能强制开启，局域网快捷传输、WebDAV 备份、自动备份、自毁模式设置、从第三方验证器导入五项敏感功能停用，打开应用时会提醒；可在开发者模式中解除限制。日志仅记录命中的信号名称，绝不记录密钥内容
- **开发者模式（默认隐藏；英文 / 简体中文）**——在「关于」页连点标题 7 次并通过身份验证后开启。提供设备完整性检测报告与详细检测日志、KeyStore 加密状态、解除 Root 安全限制、明文导出 / 明文导入、强制重新加密数据库、隐藏设置项、支持 4/5/7 位验证码；危险操作需身份验证 + 免责声明 + 逐字确认短语
- **时钟校准**——设备时间漂移时手动补偿 TOTP 时钟
- **11 种语言**——English、简体中文、繁體中文、Español、日本語、한국어、Deutsch、Русский、Français、हिन्दी、العربية
- **内置使用手册**（离线可用）；**用户协议与隐私政策**在你在「关于」里打开时才从官网获取最新版（获取失败时给出官网链接）

## ⚠ Steam Guard 使用前必读

手动添加 Steam 账户时，服务商（issuer）一栏必须填写 `Steam`，否则账户会被当作普通 TOTP 处理，验证码会错误。Steam Guard 验证码是 5 位字母数字组合，不是 6 位纯数字。

## 验证你的验证器

在线测试站 **https://otp.osmium.im** 支持 TOTP、HOTP 与 Steam Guard。测试过程在浏览器本地完成，不上传数据。

## 下载

最新正式版：**Osmium v2.7.0.7**（versionCode 997，一个通用包，内含 arm64-v8a、armeabi-v7a、x86 与 x86_64，不用再挑架构）：

| 文件 | 架构 | 下载 |
|---|---|---|
| `osmium-2.7.0.7.apk` | arm64-v8a、armeabi-v7a、x86、x86_64 | [GitHub](https://github.com/lihongxi-g/osmium-authenticator/releases/download/v2.7.0.7/osmium-2.7.0.7.apk) |

签名证书 SHA-256 指纹：`B65BB0131CAA22C45D99EA4E2C3E99B3980EAE0DC5647190F41A2878E6D88412`。

可用 [GitHub 发布页](https://github.com/lihongxi-g/osmium-authenticator/releases/tag/v2.7.0.7)的 `SHA256SUMS.txt` 校验 APK；本版改动见[发布说明](release-notes-v2.7.0.7.md)。

### F-Droid

Osmium 已上架 F-Droid：**https://f-droid.org/packages/com.safekey.authenticator/**

F-Droid 从源码构建，其配方指定的签名证书与 GitHub 版相同。包名和签名一致、目标版本码不低于已装版本时，可以覆盖安装。不要为了换渠道直接卸载，卸载会删除本地账户。

F-Droid 独立更新，实际可安装版本以 [F-Droid 包页面](https://f-droid.org/packages/com.safekey.authenticator/)为准。

## 隐私与条款

- [隐私政策](PRIVACY-zh.md)（[English](PRIVACY.md)）——官网版：[osmium.im/privacypolicy](https://osmium.im/privacypolicy/)
- [用户协议](TERMS-zh.md)（[English](TERMS.md)）——官网版：[osmium.im/useragreement](https://osmium.im/useragreement/)

应用内 设置 → 关于 展示的就是官网最新版（打开协议 / 隐私页时才去获取）。局域网传输和 WebDAV 备份均由用户主动操作触发；局域网传输使用配对码派生的端到端加密，不经过 Osmium 服务器。

## WebDAV 备份教程

各平台搭建 WebDAV 服务器的分步教程：[WEBDAV-GUIDE-zh.md](WEBDAV-GUIDE-zh.md)（[English](WEBDAV-GUIDE.md)）。WebDAV 与局域网快捷传输是两个独立功能：前者面向备份服务器，后者面向同一局域网内的另一台设备。

## 电池与后台行为

自动备份通过 Android 系统调度器执行——应用仅在备份时短暂唤醒，不驻留常驻后台服务。部分机型的省电策略可能推迟或拦截定时备份，请按 README 和应用内自动备份页面提示，为 Osmium 开启自启动及允许后台运行。从最近任务列表划掉应用，在部分系统上等同于强制停止，会清除已排程的唤醒，直到你再次手动打开应用——这与任何代码逻辑无关，请避免划掉，或为 Osmium 关闭省电限制。备份结果通知同样可能被你或系统关闭。

## 构建

```bash
./gradlew assembleRelease
./gradlew testDebugUnitTest
```

Release 构建启用 R8，只出一个通用包（arm64-v8a、armeabi-v7a、x86、x86_64）。构建环境：Gradle 9.6.0、AGP 9.5.1、Kotlin 2.4.21、Jetpack Compose BOM 2026.09.00、`compileSdk 37`、`minSdk 26`、`targetSdk 37`。GitHub Actions 会运行单元测试并构建 Release APK；正式发布资产固定命名为 `osmium-版本号.apk`。

## 内置组件

「设备完整性检测」内嵌了一个固定提交的 Google [android/keyattestation](https://github.com/android/keyattestation) 验证器源码副本（Apache-2.0，见 [keyattestation/NOTICE](keyattestation/NOTICE)），并附有明确的修改清单。其官方测试套件（`keyattestation/testdata/` 中的真机 attestation 证书链）会在 CI 中通过 `./gradlew :keyattestation:test` 运行。检测思路借鉴了社区研究（如 Duck Detector 项目）但未复用其代码；两者均在应用内「设置 → 关于 → 来源说明」中致谢。APK 内随包分发的构建期快照——`keyattestation/roots.json` 与 `app/src/main/assets/attestation_status.json`——来自 Google 公开的 attestation 端点（`android.googleapis.com/attestation/…`），由 `scripts/fetch_attestation_data.py` 在构建时尽力刷新；刷新失败时使用仓库内的上一份副本。

## 许可证

GPL-3.0-or-later，详见 [LICENSE](LICENSE) 或 [COPYING](COPYING)。

可选界面字体 **Literata** 以 SIL 开放字体许可 1.1 原样内置（仅为满足 Android 资源命名规则改为小写文件名），许可证全文随 APK 分发，并在应用内「设置 → 关于 → 来源说明」中列出；详见 [THIRD-PARTY-FONTS.md](THIRD-PARTY-FONTS.md)。
