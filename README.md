# Osmium

Osmium is a privacy-first Android TOTP/HOTP authenticator, released under the GNU GPL v3 or later. Codes are computed on-device; account data is encrypted before it is written using a non-exportable Android Keystore key. No account is required and no telemetry is collected.

> **Public format:** the encrypted export file (`.osmium`, v1) is documented for any project that wants to read it — [specification](docs/osmium-migration-format.md) · [offline decoder](scripts/osmium_transfer.py) · [test fixture](app/src/test/resources/migration-v1.osmium) (password `测试迁移🔐`).

The app itself fetches the Terms of Use and Privacy Policy from osmium.im when you open them (Settings → About), using the copy published for the installed app version (no user data is sent). All other network features are optional: user-configured WebDAV backup, update checks against the GitHub Releases API and against the version files on osmium.im (a switch each for stable releases and for preview builds, asked once on the welcome screen the first time you open each version, where the stable switch is preselected and the preview switch is not; both can be changed in Settings at any time), and user-initiated encrypted transfer between two devices on the same Wi-Fi network. External links such as GitHub and the verification lab are opened by the system browser or another app.

## Features

- **TOTP and HOTP** — SHA-1 / SHA-256 / SHA-512, 6 or 8 digits, periods from 1 to 600 seconds
- **Google Authenticator migration** — scan the “Transfer accounts” QR code and import supported accounts in a batch
- **Import from another authenticator** — migrate in Settings → Data: Google Authenticator transfer QR codes, or plaintext export files of Aegis, 2FAS, Raivo OTP, andOTP, FreeOTP/FreeOTP+, Stratum/Authenticator Pro, Proton Authenticator and Bitwarden (JSON or CSV), plus any otpauth link list (Ente Auth, Google Auth URI export) and any CSV carrying otpauth links (KeePassXC, 1Password, Dashlane); the format is detected automatically and every entry is previewed with checkboxes before merging; unsupported entries are listed with a reason instead of being silently dropped
- **Export to another authenticator** — the migration exit door, in two shapes: **straight into Google Authenticator as QR codes** (`otpauth-migration`, ten accounts per code, paged when there are more, with the entries that format cannot carry listed up front), or to a file — otpauth link list (.txt), Aegis plaintext vault (.json) or KeePassXC CSV (.csv). Files are plaintext by nature, so the screen states that, and nothing is produced before the identity check
- **Encrypted export** — write selected accounts to a password-protected `.osmium` file for other authenticators that implement the [public format](docs/osmium-migration-format.md); restoring into Osmium uses the encrypted backup, not this file
- **Appearance in one place** — Settings → Appearance gathers theme, font, text size, vibration, sorting, tags and language. The optional Gaussian blur for top bars is on by default on Android 12 and later; without dynamic colors the default palette is blue-grey.
- **Interface font** — the system font or **Literata**, each previewed in its own typeface; plus a **weight slider** whose every stop is a real bundled font file (Literata 400–900), so a heavier setting always renders heavier text. Codes deliberately stay monospace. The bundled face has no Chinese glyphs: a Chinese interface always uses the system font, and the font page explains that instead of offering settings that would do nothing (with a shortcut to the language page)
- **Text size** — a 80–200% slider behind a master switch, applied on top of the system font scale, with a live preview and a ceiling that keeps the PIN keypad and account cards intact
- **Vibration feedback** — a master switch and a 0–100% intensity slider. Every click gets a tick (buttons, switches, settings rows, the PIN keypad); scrolling, dragging and the swipe-back gesture stay silent. The app drives the vibrator itself, so it works even when the system touch-feedback switch is off
- **Encrypted backup** — export a password-protected encrypted file and restore it on a device running a compatible Osmium version. The key is derived with PBKDF2-HMAC-SHA256 (120,000 iterations) or, per feature, with Argon2id (RFC 9106 parameters) chosen under Settings → Security → Security level; the choice and its parameters are written into the file, so restoring never depends on the exporting phone's setting
- **WebDAV backup** — upload encrypted backups to a WebDAV server you configure (NAS, PC, or another phone) and restore them; the server receives ciphertext only. A server with a self-signed certificate works too: the app shows the certificate's SHA-256 fingerprint and, once you confirm it, accepts only that exact certificate. The backup password can be remembered (stored encrypted with the device Keystore) so **Back up now** does not ask every time
- **LAN quick transfer** — connect two devices to the same Wi-Fi and transfer accounts through end-to-end encryption derived from a 12-digit pairing code, which the receiver shows as a QR code the sender scans (or types by hand); no cloud server is involved; the receiver can preview and select accounts
- **Automatic backup** — schedule backups to WebDAV or the phone’s Download/Osmium folder, with configurable interval, time and retention
- **Backup result notifications** — scheduled runs report their outcome: success is silent (no sound, no banner, no badge), failure or a skipped run alerts; the lock screen shows only that a background task finished, with time and destination revealed after unlocking; can be switched off at any time
- **Permissions page** — one place under Settings listing live status for camera, notifications, biometrics, local network, storage (Android 9 and older) and the battery-optimisation exemption, with the request one tap away
- **Verification when opening from a notification** — opening the auto-backup page from a backup notification asks for the fingerprint, screen lock or app PIN (on by default, can be switched off); that page can change the backup password
- **Welcome screen, once per version** — the first time you open a given version it thanks you, links to the website, Telegram, GitHub and F-Droid, and asks about update checks in the same place instead of burying them in Settings; nothing is requested until you accept it
- **Update checks** — optionally query two independent sources per channel: the GitHub Releases API and the public version file on osmium.im (`release.json` for stable, `release-preview.json` for previews), so a blocked GitHub API does not turn a working connection into a failed check. Two independent channels (stable releases, or stable plus preview builds), asked once on that welcome screen and changeable in Settings at any time; no account or device data is sent, and the app never downloads or installs updates automatically
- **Dialogs stay put** — tapping outside a dialog no longer dismisses it, so a mistimed tap cannot throw away a confirmation; only the dialog's own buttons close it
- **Steam Guard** — manually add Steam accounts and generate 5-character alphanumeric codes
- **Hidden codes mode** — tap the dots to reveal the code and tap again to copy. Codes hide again after six seconds or when the app goes into the background. Editing and sharing stay disabled in this mode
- **Sort and search** — random, alphabetical, date-added or copy-count order; search by account name or issuer
- **Optional tags** — enable under Settings → Appearance → Tags; create multiple tags, filter accounts, and choose palette or custom `#RRGGBB` colors. When no tags exist, `Uncategorized` is not shown on the home screen
- **Security gate** — Osmium reads your saved verification preference before showing codes or a lock screen. Verification uses biometrics, your device credential or your app PIN when required. Self-destruct PIN is optional and screenshots are blocked by default
- **Verification settings** — Settings → Security → Verification settings decides which actions still ask for your identity first: export, plaintext export, import, LAN transfer, WebDAV, auto backup. The page itself is opened only after verification and is unavailable while the device looks rooted; developer mode always verifies
- **Predictive back** — the back gesture previews the transition: the screen being left follows your finger while the one underneath slides in. Switched off under Settings → Appearance
- **Device-integrity detection (on-device, offline)** — a three-layer evidence chain plus hardware-backed Key Attestation (an embedded, pinned copy of Google's verifier) rates the device L0–L3 and lists every check in the in-app integrity report; no network, no telemetry. A root-manager app alone is treated as a hint, never as proof. When root is detected, the security features are forced on and five sensitive features (LAN transfer, WebDAV backup, auto backup, self-destruct setup, third-party import) are disabled until you lift the restriction in developer mode; a reminder appears when the app opens. Only matched signal names are logged — never secrets
- **Developer mode (hidden; English / Simplified Chinese)** — unlock by tapping the About title seven times and passing verification. Adds the integrity report with a detailed inspection log, Keystore encryption status, lifting root restrictions, plaintext export/import, forced re-encryption of the local database, hiding Settings entries, and 4/5/7-digit codes; dangerous actions require verification, a disclaimer and a typed confirmation phrase
- **Clock calibration** — manually compensate for device-clock drift
- **11 languages** — English, 简体中文, 繁體中文, Español, 日本語, 한국어, Deutsch, Русский, Français, हिन्दी, العربية
- **Built-in manual** — available offline; the **Terms of Use and Privacy Policy** are fetched from osmium.im when you open them in About (a website link is shown when they can't be fetched)

## ⚠ Steam Guard — read this first

When adding a Steam account manually, enter `Steam` in the issuer field. Otherwise the account is treated as regular TOTP and its codes will be wrong. Steam Guard codes are 5-character alphanumeric strings, not 6-digit numbers.

## Verify your authenticator

The live test page at **https://otp.osmium.im** supports TOTP, HOTP and Steam Guard. The test runs in the browser and uploads nothing.

## Download

Latest stable release: **Osmium v2.7.0.7** (`versionCode 997`, one universal APK carrying arm64-v8a, armeabi-v7a, x86 and x86_64 — there is no ABI to pick):

| File | Architectures | Download |
|---|---|---|
| `osmium-2.7.0.7.apk` | arm64-v8a, armeabi-v7a, x86, x86_64 | [GitHub](https://github.com/lihongxi-g/osmium-authenticator/releases/download/v2.7.0.7/osmium-2.7.0.7.apk) |

Signing certificate SHA-256 fingerprint: `B65BB0131CAA22C45D99EA4E2C3E99B3980EAE0DC5647190F41A2878E6D88412`.

Verify the APK with `SHA256SUMS.txt` on the [GitHub Release page](https://github.com/lihongxi-g/osmium-authenticator/releases/tag/v2.7.0.7). See the [release notes](release-notes-v2.7.0.7.md) for changes.

### F-Droid

Osmium is on F-Droid: **https://f-droid.org/packages/com.safekey.authenticator/**

F-Droid builds from source and its recipe pins the same signing certificate as GitHub. An in-place upgrade is possible when the package and signature match and the destination version code is not lower. Do not uninstall just to switch channels: uninstalling removes your local accounts.

F-Droid updates independently. Check its [package page](https://f-droid.org/packages/com.safekey.authenticator/) for the versions it currently offers.

## Privacy & Terms

- [Privacy Policy](PRIVACY.md) ([中文](PRIVACY-zh.md)) — also on the website: [osmium.im/privacypolicy](https://osmium.im/privacypolicy/)
- [Terms of Use](TERMS.md) ([中文](TERMS-zh.md)) — also on the website: [osmium.im/useragreement](https://osmium.im/useragreement/)

The app shows the current version under Settings → About; it fetches each document from the website when you open it in About. LAN transfer and WebDAV backup are user-initiated; LAN transfer uses pairing-code-derived end-to-end encryption and does not pass through an Osmium server.

## WebDAV backup guide

Step-by-step setup for WebDAV servers: [WEBDAV-GUIDE.md](WEBDAV-GUIDE.md) ([中文](WEBDAV-GUIDE-zh.md)). WebDAV and LAN quick transfer are separate features: WebDAV is for a backup server, while LAN transfer is for another device on the same local network.

## Battery & background behavior

Scheduled backups use the Android system scheduler: the app wakes briefly for a backup and keeps no persistent background service. Device power policies may defer or block scheduled work, so an overdue backup is also run when you open the app, and "Back up now" runs immediately inside the app and reports its result. See the in-app Auto backup page for the permission guidance. Note that swiping the app away from the recents list counts as a force-stop on some systems and clears scheduled wake-ups until you open the app again — no application logic can override that, so avoid swiping it away or remove the battery restriction for Osmium. Backup result notifications can likewise be switched off by you or by the system.

## Building

```bash
./gradlew assembleRelease
./gradlew testDebugUnitTest
```

Release builds are minified with R8 and shipped as one universal APK covering arm64-v8a, armeabi-v7a, x86 and x86_64. Build environment: Gradle 9.6.0, AGP 9.5.1, Kotlin 2.4.21, Jetpack Compose BOM 2026.09.00, `compileSdk 37`, `minSdk 26`, `targetSdk 37`. GitHub Actions runs unit tests and builds Release APKs. Official release assets always use the format `osmium-<version>.apk`.

## Embedded components

The device-integrity feature embeds a pinned, source-level copy of Google's [android/keyattestation](https://github.com/android/keyattestation) verifier (Apache-2.0; see [keyattestation/NOTICE](keyattestation/NOTICE)) with a small set of documented modifications. Its upstream test suite — real-device attestation chains in `keyattestation/testdata/` — runs in CI via `./gradlew :keyattestation:test`. The detection heuristics take inspiration from community research (for example the Duck Detector project) without reusing any code; both are credited in the app under Settings → About → Attributions. Build-time snapshots shipped inside the APK — `keyattestation/roots.json` and `app/src/main/assets/attestation_status.json` — are sourced from Google's public attestation endpoints (`android.googleapis.com/attestation/…`) and refreshed best-effort by `scripts/fetch_attestation_data.py`; when the refresh fails, the repository copy is used.

## License

GPL-3.0-or-later. See [LICENSE](LICENSE) or [COPYING](COPYING).

The optional interface font **Literata** is bundled unmodified under the SIL Open Font License 1.1 (only the file name was lowercased for Android resources); the full licence text ships inside the APK and is listed in the app under Settings → About → Attributions. See [THIRD-PARTY-FONTS.md](THIRD-PARTY-FONTS.md).
