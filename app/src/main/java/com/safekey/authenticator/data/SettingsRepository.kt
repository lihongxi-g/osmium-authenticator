package com.safekey.authenticator.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.safekey.authenticator.security.BackupEncryptionLevel
import com.safekey.authenticator.security.CryptoManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "safekey_settings")

data class AppSettings(
    val themeMode: String = THEME_SYSTEM,
    val dynamicColor: Boolean = true,
    /** Gaussian blur backdrop behind every screen's top bar. */
    val topBarBlur: Boolean = true,
    val topBarBlurRadiusDp: Int = TOP_BAR_BLUR_RADIUS_DEFAULT_DP,
    /** Text scale in percent, 80-200; applied on top of the system font scale. */
    val fontScalePercent: Int = FONT_SCALE_PERCENT_DEFAULT,
    /** Master switch: off means Osmium's own default size, slider locked. */
    val fontScaleEnabled: Boolean = false,
    /** Interface typeface: the platform font or one of the bundled faces. */
    val fontFamily: String = FONT_FAMILY_SYSTEM,
    /**
     * Weight as a percentage of the face's available range, 0-100. 0 keeps the
     * design weights, 100 pushes every token to that face's ceiling — so the
     * same slider position means "as bold as this font goes" regardless of
     * whether the font tops out at 700 or 900.
     */
    val fontWeightBody: Int = FONT_WEIGHT_BODY_DEFAULT,
    /** Haptics: the app's own vibration is on by default; the system path is opt-in. */
    val hapticEnabled: Boolean = true,
    /** Vibration strength, 0-100. */
    val hapticIntensityPercent: Int = HAPTIC_INTENSITY_DEFAULT,
    /**
     * Predictive back: while the system back gesture runs, the screen follows
     * the finger instead of waiting for the gesture to finish. Off keeps back
     * navigation working — it just cuts to the previous screen without the
     * preview.
     */
    val predictiveBackAnimation: Boolean = true,
    /**
     * Items on the Verification settings page whose identity check the user
     * turned OFF (ids from [AppSettings.VERIFY_*]). Anything not in here still
     * asks for verification. Empty by default = every sensitive action verifies.
     */
    val verifyOptOut: Set<String> = emptySet(),
    val gateOnOpen: Boolean = true,
    val allowScreenshots: Boolean = false,
    val hideCodes: Boolean = false,
    /**
     * Show entry icons in the account list. Off by default: a fresh install
     * keeps the text-only cards, and icons only appear after the user turns
     * this on in Settings → Appearance → Icons.
     */
    val showIcons: Boolean = false,
    /**
     * Fallback for entries without an icon: a first-letter avatar in a theme
     * colour. Independent of [showIcons] so it can be switched off on its own.
     */
    val letterIcons: Boolean = true,
    /**
     * UUIDs of installed icon packs the user switched off. Packs are on by
     * default (so a freshly imported pack is usable immediately), and every
     * pack not listed here contributes icons to the picker, search and
     * auto-matching. Several packs can therefore be used together.
     */
    val disabledIconPacks: Set<String> = emptySet(),
    val timeOffsetSeconds: Int = 0,
    val sortMode: String = SORT_ADDED,
    val destroyMode: String = DESTROY_OFF,
    val failThreshold: Int = 5,
    val pinFailCount: Int = 0,
    val biometricFailCount: Int = 0,
    val autoBackupEnabled: Boolean = false,
    val autoBackupTarget: String = AUTO_BACKUP_TARGET_LOCAL,
    val autoBackupIntervalDays: Int = 1,
    val autoBackupHour: Int = 3,
    val autoBackupMinute: Int = 0,
    val autoBackupPasswordSet: Boolean = false,
    /**
     * A remembered WebDAV export password exists, so "Back up now" can skip
     * the password dialog. The password itself is Keystore-encrypted (see
     * [SettingsRepository.getWebDavBackupPassword]); this is only the flag.
     */
    val webDavBackupPasswordSet: Boolean = false,
    /**
     * The user accepted the plaintext-HTTP warning once, so saving an http://
     * WebDAV address (and therefore every backup, which persists the config)
     * no longer raises the dialog.
     */
    val webDavHttpWarningAcknowledged: Boolean = false,
    val autoBackupKeepCount: Int = 5,
    val autoBackupLastTime: Long = 0L,
    val autoBackupLastError: String = "",
    /** When a run last *started* (survives a run that dies without a result). */
    val autoBackupLastAttempt: Long = 0L,
    /**
     * A run has started and has not written a result yet. Cleared in the same
     * edit that stores the result, so a completed run can never leave a stale
     * "未完成" line next to its own success/failure.
     */
    val autoBackupPending: Boolean = false,
    /** Send a notification when an unattended backup finishes. */
    val autoBackupNotify: Boolean = true,
    /**
     * When the schedule was last changed by the user (time / interval / target /
     * switch).
     *
     * Kept for the record and for older installs' stored value only: duplicate
     * triggers are now deduped by *slot*
     * ([com.safekey.authenticator.backup.AutoBackupScheduler.classifyTrigger]),
     * which covers this case by itself — a slot the user just moved the time to
     * is newer than the last success, so it is never absorbed, and no escape
     * hatch that also lets a second trigger through is needed.
     */
    val autoBackupConfigChangedAt: Long = 0L,
    /**
     * Ask for identity verification when the auto-backup page is opened from a
     * backup notification. That page can change the backup password, so on a
     * device whose screen is already unlocked a stranger tapping the
     * notification would otherwise own the backups. Not applied while "verify on
     * open" is on — the open gate already verified that same entry.
     */
    val autoBackupNotifyRequireAuth: Boolean = true,
    /**
     * Encryption level per write path ([BackupEncryptionLevel.id]). Each
     * feature is chosen separately so a user can keep the scheduled backup
     * compatible while exporting a stronger file, or the other way round.
     * LAN transfer has no level: it uses its own ephemeral session key.
     */
    val backupKdfExportLevel: String = BackupEncryptionLevel.MEDIUM.id,
    val backupKdfWebDavLevel: String = BackupEncryptionLevel.MEDIUM.id,
    val backupKdfAutoLevel: String = BackupEncryptionLevel.MEDIUM.id,
    val autoCheckUpdates: Boolean = false,
    /**
     * Also look at pre-releases (beta / preview builds). Off by default: a
     * preview is a test build and must never arrive uninvited.
     */
    val checkPreviewUpdates: Boolean = false,
    val tagsEnabled: Boolean = true,
    // ---- root hardening / developer mode (2.4.2) ----
    val devModeEnabled: Boolean = false,
    val devDisableRootSecurity: Boolean = false,
    val devPlaintextExport: Boolean = false,

    val devHiddenFeatures: Set<String> = emptySet(),
    // ---- integrity detection logging (2026-09) ----
    val devDetailedLogging: Boolean = false,
    /** User asked not to be reminded about setting a PIN on a device without biometrics. */
    val pinReminderSilenced: Boolean = false,
    /**
     * versionName of the last build whose welcome dialog was shown. Empty on a
     * fresh install; compared against the running build so every version opens
     * the dialog exactly once.
     */
    val welcomeShownVersion: String = "",
    /**
     * True only for values that actually came out of DataStore.
     *
     * The ViewModel's StateFlow starts at `AppSettings()`, i.e. loaded = false,
     * and a cold start reaches `MainActivity.onStart` before the first DataStore
     * read lands. Anything that acts on a stored setting has to wait for this
     * flag — treating the defaults as the user's choice is what silently skipped
     * the update check on every first launch.
     */
    val loaded: Boolean = false
) {
    companion object {
        const val THEME_SYSTEM = "system"
        const val SORT_RANDOM = "random"
        const val SORT_ALPHA = "alpha"
        const val SORT_ADDED = "added"
        const val SORT_COPIES = "copies"
        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"

        // Keep the original 28dp backdrop on upgrade unless a radius is saved.
        const val TOP_BAR_BLUR_RADIUS_MIN_DP = 8
        const val TOP_BAR_BLUR_RADIUS_MAX_DP = 48
        const val TOP_BAR_BLUR_RADIUS_DEFAULT_DP = 28

        fun clampTopBarBlurRadiusDp(radiusDp: Int?): Int =
            (radiusDp ?: TOP_BAR_BLUR_RADIUS_DEFAULT_DP)
                .coerceIn(TOP_BAR_BLUR_RADIUS_MIN_DP, TOP_BAR_BLUR_RADIUS_MAX_DP)

        // ---- text size ----
        const val FONT_SCALE_PERCENT_MIN = 80
        const val FONT_SCALE_PERCENT_MAX = 200
        const val FONT_SCALE_PERCENT_STEP = 5
        const val FONT_SCALE_PERCENT_DEFAULT = 100

        /**
         * Ceiling for the combined scale (app percent × system font scale).
         *
         * The PIN keypad is a fixed 72dp circle holding a headlineSmall digit:
         * at 2.0 the 32sp line box is 64dp and still fits, at 2.6 it is 83dp
         * and clips. The keypad also cannot grow sideways — three 72dp keys
         * plus gaps already use 232dp of a 360dp screen — so the text has to
         * stop growing, not the key.
         */
        const val FONT_SCALE_MAX_COMPOSITE = 2.0f

        // ---- typeface ----
        /** Follow the platform font. */
        const val FONT_FAMILY_SYSTEM = "system"
        /**
         * Retired: the Lora face is no longer bundled. The key is kept only so
         * the stored preference of older installs still resolves — it now
         * renders as Literata (see `interfaceFontFamily`).
         */
        const val FONT_FAMILY_LORA = "lora"
        /** The bundled face, shipped under the SIL OFL 1.1. */
        const val FONT_FAMILY_LITERATA = "literata"

        /**
         * Weight slider, as a percentage of each face's available range, so a
         * given position is the same *visual* idea on every font: 0% = design
         * weight, 100% = that face's boldest.
         */
        /**
         * Weight slider: the **absolute weight of body text**, snapped to the
         * files each face ships (400, 500, ... up to that face's ceiling).
         *
         * Every slider stop is a real file, so a changed position always means
         * visibly heavier glyphs — the previous percentage/variable-axis
         * approach could land between files and look like nothing happened.
         */
        const val FONT_WEIGHT_BODY_MIN = 400
        const val FONT_WEIGHT_BODY_MAX = 900
        const val FONT_WEIGHT_BODY_STEP = 100
        const val FONT_WEIGHT_BODY_DEFAULT = 400

        /** Boldest file each bundled face ships; the system font has none. */
        fun fontWeightCeiling(key: String): Int = when (key) {
            // Legacy Lora preferences resolve to Literata, so they get its ceiling.
            FONT_FAMILY_LORA, FONT_FAMILY_LITERATA -> 900
            else -> FONT_WEIGHT_BODY_MIN
        }

        /** Body weight clamped into what [key] can actually render. */
        fun clampFontWeightBody(weight: Int, key: String): Int =
            weight.coerceIn(FONT_WEIGHT_BODY_MIN, fontWeightCeiling(key))

        /**
         * How far every type token moves: the difference between the chosen
         * body weight and the design baseline. Tokens keep their relative
         * order, so a title never ends up lighter than body text.
         */
        fun fontWeightDelta(weight: Int, key: String): Int =
            clampFontWeightBody(weight, key) - FONT_WEIGHT_BODY_MIN

        /** Slider stops for [key], e.g. 400/500/600/700 for Lora. */
        fun fontWeightStops(key: String): List<Int> {
            val ceiling = fontWeightCeiling(key)
            return (FONT_WEIGHT_BODY_MIN..ceiling step FONT_WEIGHT_BODY_STEP).toList()
        }

        /** Rounds a raw slider value onto [key]'s stop grid. */
        fun snapFontWeightBody(value: Int, key: String): Int {
            val stops = fontWeightStops(key)
            val clamped = value.coerceIn(stops.first(), stops.last())
            return stops.minByOrNull { kotlin.math.abs(it - clamped) } ?: stops.first()
        }

        /** Every value the font setting accepts; anything else stores "system". */
        val FONT_FAMILY_CHOICES = setOf(
            FONT_FAMILY_SYSTEM,
            FONT_FAMILY_LORA,
            FONT_FAMILY_LITERATA
        )

        // ---- haptics ----
        const val HAPTIC_INTENSITY_MIN = 0
        const val HAPTIC_INTENSITY_MAX = 100
        const val HAPTIC_INTENSITY_STEP = 5
        const val HAPTIC_INTENSITY_DEFAULT = 60

        /**
         * Amplitude for [VibrationEffect.createOneShot] on a 1-255 scale.
         * 0% is 1 (the weakest the platform accepts) — the master switch, not
         * a zero amplitude, is what turns the feedback off.
         */
        fun hapticAmplitude(percent: Int): Int =
            1 + percent.coerceIn(HAPTIC_INTENSITY_MIN, HAPTIC_INTENSITY_MAX) * 254 / 100

        /**
         * Tick length: 25-60 ms, longer the stronger the setting.
         *
         * 10-20 ms (the first cut) is below what most phones render as a
         * noticeable buzz — the tick was effectively invisible.
         */
        fun hapticDurationMs(percent: Int): Long =
            25L + percent.coerceIn(HAPTIC_INTENSITY_MIN, HAPTIC_INTENSITY_MAX) * 35L / 100

        /**
         * Step ids written by the 2.6.2 test builds. Kept so an install that
         * already picked a step keeps that size after the slider landed.
         */
        fun fontScalePercentOfLegacyStep(id: String): Int = when (id) {
            "small" -> 90
            "large" -> 115
            "xlarge" -> 130
            else -> FONT_SCALE_PERCENT_DEFAULT
        }

        /**
         * Percent actually applied on top of [systemFontScale].
         *
         * The master switch wins: off means Osmium's own default typography
         * (1.0) no matter what the slider says. Values at or below 100% are
         * returned as they are — the user may legitimately want smaller text,
         * and "100%" must stay exactly the system size even on a ROM whose
         * scale is above 200%. Larger values are capped so the combined scale
         * stops at [FONT_SCALE_MAX_COMPOSITE]; past that point they add
         * nothing rather than shrinking the system's own text.
         */
        fun effectiveFontScale(enabled: Boolean, percent: Int, systemFontScale: Float): Float {
            if (!enabled) return 1f
            val step = percent.coerceIn(FONT_SCALE_PERCENT_MIN, FONT_SCALE_PERCENT_MAX) / 100f
            if (step <= 1f) return step
            return maxOf(1f, minOf(step, FONT_SCALE_MAX_COMPOSITE / systemFontScale))
        }

        const val DESTROY_OFF = "off"
        const val DESTROY_PIN = "destroy_pin"
        const val DESTROY_FAIL_COUNT = "fail_count"

        /**
         * Hidden-feature id (developer mode → hide settings entries) for the
         * Android integrity detection entry. Hiding it hides the settings row
         * AND keeps the automatic startup scan off — the user asked for the
         * feature to be gone, not for it to keep running unseen.
         */
        const val HIDDEN_FEATURE_INTEGRITY = "integrity"

        const val AUTO_BACKUP_TARGET_WEBDAV = "webdav"
        const val AUTO_BACKUP_TARGET_LOCAL = "local"

        // ---- Verification settings page (2.6.6) ---------------------------------
        // Ids of the actions that ask for identity verification before they
        // run. The Verification settings page lets the user turn that check
        // off per id; the ids below are the single source of truth for both
        // that page and the checks in SettingsScreen.
        const val VERIFY_EXPORT = "export"
        const val VERIFY_EXPORT_OTHER = "exportOther"
        const val VERIFY_IMPORT = "import"
        const val VERIFY_LAN = "lan"
        const val VERIFY_WEBDAV = "webdav"
        const val VERIFY_AUTO_BACKUP = "autobackup"
        const val VERIFY_DEVELOPER = "developer"

        /**
         * Ids whose check can never be turned off from the page: entering
         * developer mode can disable the root security restriction, so it
         * always verifies. The page itself is not listed here — it is not a
         * toggle at all, it always verifies on entry.
         */
        val VERIFY_ALWAYS_ON = setOf(VERIFY_DEVELOPER)

        /** How many auto-backups to keep per target; older ones are pruned. */
        const val AUTO_BACKUP_KEEP_DEFAULT = 5
        const val AUTO_BACKUP_KEEP_MAX = 10
    }
}

class SettingsRepository(
    private val context: Context,
    private val crypto: CryptoManager
) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        /** Legacy step id from the 2.6.2 test builds; read-only fallback. */
        val FONT_SIZE = stringPreferencesKey("font_size")
        val FONT_SCALE_PERCENT = intPreferencesKey("font_scale_percent")
        val FONT_SCALE_ENABLED = booleanPreferencesKey("font_scale_enabled")
        val FONT_FAMILY = stringPreferencesKey("font_family")
        val FONT_WEIGHT_BODY = intPreferencesKey("font_weight_body")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val HAPTIC_INTENSITY = intPreferencesKey("haptic_intensity_percent")
        val PREDICTIVE_BACK = booleanPreferencesKey("predictive_back_animation")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val TOP_BAR_BLUR = booleanPreferencesKey("top_bar_blur")
        val TOP_BAR_BLUR_RADIUS_DP = intPreferencesKey("top_bar_blur_radius_dp")
        val GATE_ON_OPEN = booleanPreferencesKey("gate_on_open")
        val ALLOW_SCREENSHOTS = booleanPreferencesKey("allow_screenshots")
        val HIDE_CODES = booleanPreferencesKey("hide_codes")
        val SHOW_ICONS = booleanPreferencesKey("show_icons")
        val LETTER_ICONS = booleanPreferencesKey("letter_icons")
        /** Icon pack UUIDs the user switched off; absent = every pack is on. */
        val ICON_PACKS_DISABLED = stringSetPreferencesKey("icon_packs_disabled")
        val SORT_MODE = stringPreferencesKey("sort_mode")
        val TIME_OFFSET = intPreferencesKey("time_offset_seconds")
        val DESTROY_MODE = stringPreferencesKey("destroy_mode")
        val FAIL_THRESHOLD = intPreferencesKey("fail_threshold")
        val PIN_FAIL_COUNT = intPreferencesKey("pin_fail_count")
        val BIOMETRIC_FAIL_COUNT = intPreferencesKey("biometric_fail_count")
        val WEBDAV_URL = stringPreferencesKey("webdav_url")
        val WEBDAV_USER = stringPreferencesKey("webdav_user")
        val WEBDAV_PASS_IV = stringPreferencesKey("webdav_pass_iv")
        val WEBDAV_PASS_CT = stringPreferencesKey("webdav_pass_ct")
        val WEBDAV_CERT_SHA256 = stringPreferencesKey("webdav_cert_sha256")
        /** One-time acknowledgement of the plaintext-HTTP warning. */
        val WEBDAV_HTTP_ACK = booleanPreferencesKey("webdav_http_ack")
        /** Export password the user chose to remember for WebDAV backups. */
        val WEBDAV_BACKUP_PASS_IV = stringPreferencesKey("webdav_backup_pass_iv")
        val WEBDAV_BACKUP_PASS_CT = stringPreferencesKey("webdav_backup_pass_ct")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val AUTO_BACKUP_TARGET = stringPreferencesKey("auto_backup_target")
        val AUTO_BACKUP_INTERVAL = intPreferencesKey("auto_backup_interval_days")
        val AUTO_BACKUP_HOUR = intPreferencesKey("auto_backup_hour")
        val AUTO_BACKUP_MINUTE = intPreferencesKey("auto_backup_minute")
        val AUTO_BACKUP_PASS_IV = stringPreferencesKey("auto_backup_pass_iv")
        val AUTO_BACKUP_PASS_CT = stringPreferencesKey("auto_backup_pass_ct")
        val AUTO_BACKUP_KEEP = intPreferencesKey("auto_backup_keep_count")
        val AUTO_BACKUP_LAST_TIME = longPreferencesKey("auto_backup_last_time")
        val AUTO_BACKUP_LAST_ERROR = stringPreferencesKey("auto_backup_last_error")
        val AUTO_BACKUP_LAST_ATTEMPT = longPreferencesKey("auto_backup_last_attempt")
        val AUTO_BACKUP_PENDING = booleanPreferencesKey("auto_backup_pending")
        val AUTO_BACKUP_NOTIFY = booleanPreferencesKey("auto_backup_notify")
        val AUTO_BACKUP_CONFIG_CHANGED = longPreferencesKey("auto_backup_config_changed")
        val AUTO_BACKUP_NOTIFY_AUTH = booleanPreferencesKey("auto_backup_notify_auth")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val CHECK_PREVIEW_UPDATES = booleanPreferencesKey("check_preview_updates")
        val WELCOME_SHOWN_VERSION = stringPreferencesKey("welcome_shown_version")
        val TAGS_ENABLED = booleanPreferencesKey("tags_enabled")
        val DEV_MODE_ENABLED = booleanPreferencesKey("dev_mode_enabled")
        val DEV_DISABLE_ROOT_SECURITY = booleanPreferencesKey("dev_disable_root_security")
        val DEV_PLAINTEXT_EXPORT = booleanPreferencesKey("dev_plaintext_export")

        val DEV_HIDDEN_FEATURES = stringSetPreferencesKey("dev_hidden_features")
        /** Verification settings page: ids whose identity check is turned off. */
        val VERIFY_OPT_OUT = stringSetPreferencesKey("verify_opt_out")
        val DEV_DETAILED_LOGGING = booleanPreferencesKey("dev_detailed_logging")
        val PIN_REMINDER_SILENCED = booleanPreferencesKey("pin_reminder_silenced")
        /** File-export encryption level; see [BackupEncryptionLevel]. */
        val BACKUP_KDF_LEVEL = stringPreferencesKey("backup_kdf_level")
        val BACKUP_KDF_EXPORT = stringPreferencesKey("backup_kdf_export_level")
        val BACKUP_KDF_WEBDAV = stringPreferencesKey("backup_kdf_webdav_level")
        val BACKUP_KDF_AUTO = stringPreferencesKey("backup_kdf_auto_level")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            themeMode = prefs[Keys.THEME_MODE] ?: AppSettings.THEME_SYSTEM,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: true,
            topBarBlur = prefs[Keys.TOP_BAR_BLUR] ?: true,
            topBarBlurRadiusDp = AppSettings.clampTopBarBlurRadiusDp(prefs[Keys.TOP_BAR_BLUR_RADIUS_DP]),
            fontScalePercent = prefs[Keys.FONT_SCALE_PERCENT]
                ?: prefs[Keys.FONT_SIZE]?.let { AppSettings.fontScalePercentOfLegacyStep(it) }
                ?: AppSettings.FONT_SCALE_PERCENT_DEFAULT,
            fontScaleEnabled = prefs[Keys.FONT_SCALE_ENABLED] ?: false,
            fontFamily = (prefs[Keys.FONT_FAMILY] ?: AppSettings.FONT_FAMILY_SYSTEM)
                .takeIf { it in AppSettings.FONT_FAMILY_CHOICES }
                ?: AppSettings.FONT_FAMILY_SYSTEM,
            fontWeightBody = (prefs[Keys.FONT_WEIGHT_BODY] ?: AppSettings.FONT_WEIGHT_BODY_DEFAULT)
                .coerceIn(AppSettings.FONT_WEIGHT_BODY_MIN, AppSettings.FONT_WEIGHT_BODY_MAX),
            hapticEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
            hapticIntensityPercent = (prefs[Keys.HAPTIC_INTENSITY]
                ?: AppSettings.HAPTIC_INTENSITY_DEFAULT)
                .coerceIn(AppSettings.HAPTIC_INTENSITY_MIN, AppSettings.HAPTIC_INTENSITY_MAX),
            predictiveBackAnimation = prefs[Keys.PREDICTIVE_BACK] ?: true,
            gateOnOpen = prefs[Keys.GATE_ON_OPEN] ?: true,
            allowScreenshots = prefs[Keys.ALLOW_SCREENSHOTS] ?: false,
            hideCodes = prefs[Keys.HIDE_CODES] ?: false,
            showIcons = prefs[Keys.SHOW_ICONS] ?: false,
            letterIcons = prefs[Keys.LETTER_ICONS] ?: true,
            disabledIconPacks = prefs[Keys.ICON_PACKS_DISABLED] ?: emptySet(),
            sortMode = prefs[Keys.SORT_MODE] ?: AppSettings.SORT_ADDED,
            timeOffsetSeconds = prefs[Keys.TIME_OFFSET] ?: 0,
            destroyMode = prefs[Keys.DESTROY_MODE] ?: AppSettings.DESTROY_OFF,
            failThreshold = prefs[Keys.FAIL_THRESHOLD] ?: 5,
            pinFailCount = prefs[Keys.PIN_FAIL_COUNT] ?: 0,
            biometricFailCount = prefs[Keys.BIOMETRIC_FAIL_COUNT] ?: 0,
            autoBackupEnabled = prefs[Keys.AUTO_BACKUP_ENABLED] ?: false,
            autoBackupTarget = prefs[Keys.AUTO_BACKUP_TARGET] ?: AppSettings.AUTO_BACKUP_TARGET_LOCAL,
            autoBackupIntervalDays = prefs[Keys.AUTO_BACKUP_INTERVAL] ?: 1,
            autoBackupHour = prefs[Keys.AUTO_BACKUP_HOUR] ?: 3,
            autoBackupMinute = prefs[Keys.AUTO_BACKUP_MINUTE] ?: 0,
            autoBackupPasswordSet = prefs[Keys.AUTO_BACKUP_PASS_IV] != null,
            webDavBackupPasswordSet = prefs[Keys.WEBDAV_BACKUP_PASS_IV] != null,
            webDavHttpWarningAcknowledged = prefs[Keys.WEBDAV_HTTP_ACK] ?: false,
            autoBackupKeepCount = prefs[Keys.AUTO_BACKUP_KEEP] ?: AppSettings.AUTO_BACKUP_KEEP_DEFAULT,
            autoBackupLastTime = prefs[Keys.AUTO_BACKUP_LAST_TIME] ?: 0L,
            autoBackupLastError = prefs[Keys.AUTO_BACKUP_LAST_ERROR] ?: "",
            autoBackupLastAttempt = prefs[Keys.AUTO_BACKUP_LAST_ATTEMPT] ?: 0L,
            autoBackupPending = prefs[Keys.AUTO_BACKUP_PENDING] ?: false,
            autoBackupNotify = prefs[Keys.AUTO_BACKUP_NOTIFY] ?: true,
            autoBackupConfigChangedAt = prefs[Keys.AUTO_BACKUP_CONFIG_CHANGED] ?: 0L,
            autoBackupNotifyRequireAuth = prefs[Keys.AUTO_BACKUP_NOTIFY_AUTH] ?: true,
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: false,
            checkPreviewUpdates = prefs[Keys.CHECK_PREVIEW_UPDATES] ?: false,
            tagsEnabled = prefs[Keys.TAGS_ENABLED] ?: true,
            devModeEnabled = prefs[Keys.DEV_MODE_ENABLED] ?: false,
            devDisableRootSecurity = prefs[Keys.DEV_DISABLE_ROOT_SECURITY] ?: false,
            devPlaintextExport = prefs[Keys.DEV_PLAINTEXT_EXPORT] ?: false,

            devHiddenFeatures = prefs[Keys.DEV_HIDDEN_FEATURES] ?: emptySet(),
            verifyOptOut = prefs[Keys.VERIFY_OPT_OUT] ?: emptySet(),
            devDetailedLogging = prefs[Keys.DEV_DETAILED_LOGGING] ?: false,
            pinReminderSilenced = prefs[Keys.PIN_REMINDER_SILENCED] ?: false,
            // The single pre-2.6.6.3 key seeds all three paths on upgrade.
            backupKdfExportLevel = BackupEncryptionLevel.fromId(
                prefs[Keys.BACKUP_KDF_EXPORT] ?: prefs[Keys.BACKUP_KDF_LEVEL]
            ).id,
            backupKdfWebDavLevel = BackupEncryptionLevel.fromId(
                prefs[Keys.BACKUP_KDF_WEBDAV] ?: prefs[Keys.BACKUP_KDF_LEVEL]
            ).id,
            backupKdfAutoLevel = BackupEncryptionLevel.fromId(
                prefs[Keys.BACKUP_KDF_AUTO] ?: prefs[Keys.BACKUP_KDF_LEVEL]
            ).id,
            welcomeShownVersion = prefs[Keys.WELCOME_SHOWN_VERSION] ?: "",
            // Anything that arrived from DataStore is, by definition, loaded.
            loaded = true
        )
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setTopBarBlur(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TOP_BAR_BLUR] = enabled }
    }

    suspend fun setTopBarBlurRadiusDp(radiusDp: Int) {
        context.dataStore.edit { it[Keys.TOP_BAR_BLUR_RADIUS_DP] = AppSettings.clampTopBarBlurRadiusDp(radiusDp) }
    }

    /** Absolute body weight (400-900); clamped, ignored by the platform font. */
    suspend fun setFontWeightBody(weight: Int) {
        context.dataStore.edit {
            it[Keys.FONT_WEIGHT_BODY] = weight.coerceIn(
                AppSettings.FONT_WEIGHT_BODY_MIN,
                AppSettings.FONT_WEIGHT_BODY_MAX
            )
        }
    }

    /** One of [AppSettings.FONT_FAMILY_CHOICES]; anything else stores "system". */
    suspend fun setFontFamily(family: String) {
        val safe = if (family in AppSettings.FONT_FAMILY_CHOICES) {
            family
        } else {
            AppSettings.FONT_FAMILY_SYSTEM
        }
        context.dataStore.edit { it[Keys.FONT_FAMILY] = safe }
    }

    /** Off restores Osmium's own default typography and locks the slider. */
    suspend fun setFontScaleEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FONT_SCALE_ENABLED] = enabled }
    }

    /**
     * The master switch only decides *whether* the app vibrates. "Follow
     * system" decides the strength, so the two settings never overwrite each
     * other.
     */
    suspend fun setHapticEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTIC_ENABLED] = enabled }
    }

    suspend fun setPredictiveBackAnimation(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PREDICTIVE_BACK] = enabled }
    }

    suspend fun setHapticIntensityPercent(percent: Int) {
        context.dataStore.edit {
            it[Keys.HAPTIC_INTENSITY] = percent.coerceIn(
                AppSettings.HAPTIC_INTENSITY_MIN,
                AppSettings.HAPTIC_INTENSITY_MAX
            )
        }
    }

    /** Out-of-range values are clamped, not stored. */
    suspend fun setFontScalePercent(percent: Int) {
        context.dataStore.edit {
            it[Keys.FONT_SCALE_PERCENT] =
                percent.coerceIn(
                    AppSettings.FONT_SCALE_PERCENT_MIN,
                    AppSettings.FONT_SCALE_PERCENT_MAX
                )
        }
    }

    suspend fun setGateOnOpen(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GATE_ON_OPEN] = enabled }
    }

    suspend fun setAllowScreenshots(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ALLOW_SCREENSHOTS] = enabled }
    }

    suspend fun setHideCodes(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_CODES] = enabled }
    }

    suspend fun setShowIcons(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_ICONS] = enabled }
    }

    suspend fun setLetterIcons(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LETTER_ICONS] = enabled }
    }

    /** Turns one installed icon pack on or off for picking and auto-matching. */
    suspend fun setIconPackEnabled(uuid: String, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            val disabled = prefs[Keys.ICON_PACKS_DISABLED] ?: emptySet()
            prefs[Keys.ICON_PACKS_DISABLED] = if (enabled) disabled - uuid else disabled + uuid
        }
    }

    suspend fun setSortMode(mode: String) {
        context.dataStore.edit { it[Keys.SORT_MODE] = mode }
    }

    suspend fun setTimeOffsetSeconds(offset: Int) {
        context.dataStore.edit { it[Keys.TIME_OFFSET] = offset }
    }

    suspend fun setDestroyMode(mode: String) {
        context.dataStore.edit { it[Keys.DESTROY_MODE] = mode }
    }

    suspend fun setFailThreshold(threshold: Int) {
        context.dataStore.edit { it[Keys.FAIL_THRESHOLD] = threshold }
    }

    suspend fun setPinFailCount(count: Int) {
        context.dataStore.edit { it[Keys.PIN_FAIL_COUNT] = count }
    }

    suspend fun setBiometricFailCount(count: Int) {
        context.dataStore.edit { it[Keys.BIOMETRIC_FAIL_COUNT] = count }
    }

    // ------------------------------------------------------- auto backup

    suspend fun setAutoBackupEnabled(enabled: Boolean) {
        context.dataStore.edit {
            it[Keys.AUTO_BACKUP_ENABLED] = enabled
            it[Keys.AUTO_BACKUP_CONFIG_CHANGED] = System.currentTimeMillis()
        }
    }

    suspend fun setAutoBackupTarget(target: String) {
        context.dataStore.edit {
            it[Keys.AUTO_BACKUP_TARGET] = target
            it[Keys.AUTO_BACKUP_CONFIG_CHANGED] = System.currentTimeMillis()
        }
    }

    suspend fun setAutoBackupIntervalDays(days: Int) {
        context.dataStore.edit {
            it[Keys.AUTO_BACKUP_INTERVAL] = days.coerceIn(1, 365)
            it[Keys.AUTO_BACKUP_CONFIG_CHANGED] = System.currentTimeMillis()
        }
    }

    suspend fun setAutoBackupTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.AUTO_BACKUP_HOUR] = hour.coerceIn(0, 23)
            it[Keys.AUTO_BACKUP_MINUTE] = minute.coerceIn(0, 59)
            it[Keys.AUTO_BACKUP_CONFIG_CHANGED] = System.currentTimeMillis()
        }
    }

    /**
     * Store the export password used by unattended scheduled backups,
     * encrypted with the Android Keystore key — same storage as the WebDAV
     * server password. Without this the scheduled worker has no password
     * to encrypt the backup file with.
     */
    suspend fun setAutoBackupPassword(password: String) {
        context.dataStore.edit { prefs ->
            if (password.isEmpty()) {
                prefs.remove(Keys.AUTO_BACKUP_PASS_IV)
                prefs.remove(Keys.AUTO_BACKUP_PASS_CT)
            } else {
                val field = crypto.encrypt(password)
                prefs[Keys.AUTO_BACKUP_PASS_IV] = field.iv
                prefs[Keys.AUTO_BACKUP_PASS_CT] = field.ciphertext
            }
        }
    }

    /** Decrypt the stored auto-backup password; null when none is set. */
    suspend fun getAutoBackupPassword(): String? {
        val prefs = context.dataStore.data.first()
        val iv = prefs[Keys.AUTO_BACKUP_PASS_IV] ?: return null
        val ct = prefs[Keys.AUTO_BACKUP_PASS_CT] ?: return null
        return try {
            crypto.decrypt(CryptoManager.EncryptedField(iv, ct))
        } catch (e: Exception) {
            // Corrupt password record — fall back to null rather than crash
            null
        }
    }

    suspend fun setAutoBackupNotify(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_BACKUP_NOTIFY] = enabled }
    }

    /** Identity check before the page is opened from a backup notification. */
    suspend fun setAutoBackupNotifyRequireAuth(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_BACKUP_NOTIFY_AUTH] = enabled }
    }

    /** Mark that a run is starting, before any work happens. */
    suspend fun setAutoBackupAttempt(time: Long) {
        context.dataStore.edit {
            it[Keys.AUTO_BACKUP_LAST_ATTEMPT] = time
            it[Keys.AUTO_BACKUP_PENDING] = true
        }
    }

    /** Result of the last auto-backup run: empty error = success. */
    suspend fun setAutoBackupResult(error: String, time: Long) {
        context.dataStore.edit {
            it[Keys.AUTO_BACKUP_LAST_TIME] = time
            it[Keys.AUTO_BACKUP_LAST_ERROR] = error
            // A result settles the attempt marker atomically: success/failure
            // and "未完成" must never be visible at the same time.
            it[Keys.AUTO_BACKUP_PENDING] = false
        }
    }

    suspend fun setAutoBackupKeepCount(count: Int) {
        context.dataStore.edit {
            it[Keys.AUTO_BACKUP_KEEP] = count.coerceIn(1, AppSettings.AUTO_BACKUP_KEEP_MAX)
        }
    }

    // ------------------------------------------------------ update checks

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_CHECK_UPDATES] = enabled }
    }

    /**
     * Preview channel: also offer pre-releases. Independent of the stable
     * switch — a user may want betas only, or stable only, or both.
     */
    suspend fun setCheckPreviewUpdates(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CHECK_PREVIEW_UPDATES] = enabled }
    }

    /**
     * Records that the welcome dialog was shown for [version], so the same
     * build never opens it twice (a newer version shows it again).
     */
    suspend fun setWelcomeShownVersion(version: String) {
        context.dataStore.edit { it[Keys.WELCOME_SHOWN_VERSION] = version }
    }

    suspend fun setTagsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TAGS_ENABLED] = enabled }
    }

    // -------------------------------------- root hardening / developer mode (2.4.2)

    suspend fun setDevModeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DEV_MODE_ENABLED] = enabled }
    }

    suspend fun setDevDisableRootSecurity(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DEV_DISABLE_ROOT_SECURITY] = enabled }
    }

    suspend fun setDevPlaintextExport(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DEV_PLAINTEXT_EXPORT] = enabled }
    }


    suspend fun setDevHiddenFeatures(ids: Set<String>) {
        context.dataStore.edit { it[Keys.DEV_HIDDEN_FEATURES] = ids }
    }

    /** Turn the identity check for one [AppSettings.VERIFY_*] id on or off. */
    suspend fun setVerifyRequired(id: String, required: Boolean) {
        if (id in AppSettings.VERIFY_ALWAYS_ON) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.VERIFY_OPT_OUT] ?: emptySet()
            prefs[Keys.VERIFY_OPT_OUT] = if (required) current - id else current + id
        }
    }

    suspend fun setPinReminderSilenced(silenced: Boolean) {
        context.dataStore.edit { it[Keys.PIN_REMINDER_SILENCED] = silenced }
    }

    /**
     * Stored as-is; every write path clamps it to what the current phone can
     * run, so a preference synced from a bigger device never blocks an export.
     */
    suspend fun setBackupExportLevel(level: String) {
        context.dataStore.edit { it[Keys.BACKUP_KDF_EXPORT] = level }
    }

    suspend fun setBackupWebDavLevel(level: String) {
        context.dataStore.edit { it[Keys.BACKUP_KDF_WEBDAV] = level }
    }

    suspend fun setBackupAutoLevel(level: String) {
        context.dataStore.edit { it[Keys.BACKUP_KDF_AUTO] = level }
    }

    suspend fun setDevDetailedLogging(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DEV_DETAILED_LOGGING] = enabled }
    }

    // ------------------------------------------------------ WebDAV backup

    /** The saved WebDAV server, with the password decrypted on read; null when
     *  no server is configured yet. */
    val webDavConfig: Flow<WebDavServerConfig?> = context.dataStore.data.map { prefs ->
        val url = prefs[Keys.WEBDAV_URL]?.takeIf { it.isNotBlank() } ?: return@map null
        val user = prefs[Keys.WEBDAV_USER] ?: ""
        val iv = prefs[Keys.WEBDAV_PASS_IV]
        val ct = prefs[Keys.WEBDAV_PASS_CT]
        val password = if (iv != null && ct != null) {
            try {
                crypto.decrypt(CryptoManager.EncryptedField(iv, ct))
            } catch (e: Exception) {
                // Corrupt password record — fall back to blank rather than crash
                ""
            }
        } else ""
        val certSha256 = prefs[Keys.WEBDAV_CERT_SHA256] ?: ""
        WebDavServerConfig(
            baseUrl = url,
            username = user,
            password = password,
            trustedCertSha256 = certSha256
        )
    }

    /** Persist the server config; the password is encrypted with the
     *  Android Keystore key before it touches disk. */
    suspend fun setWebDavConfig(config: WebDavServerConfig?) {
        context.dataStore.edit { prefs ->
            if (config == null || config.baseUrl.isBlank()) {
                prefs.remove(Keys.WEBDAV_URL)
                prefs.remove(Keys.WEBDAV_USER)
                prefs.remove(Keys.WEBDAV_PASS_IV)
                prefs.remove(Keys.WEBDAV_PASS_CT)
                prefs.remove(Keys.WEBDAV_CERT_SHA256)
            } else {
                prefs[Keys.WEBDAV_URL] = config.baseUrl.trim()
                prefs[Keys.WEBDAV_USER] = config.username
                if (config.password.isEmpty()) {
                    prefs.remove(Keys.WEBDAV_PASS_IV)
                    prefs.remove(Keys.WEBDAV_PASS_CT)
                } else {
                    val field = crypto.encrypt(config.password)
                    prefs[Keys.WEBDAV_PASS_IV] = field.iv
                    prefs[Keys.WEBDAV_PASS_CT] = field.ciphertext
                }
                // A certificate pin is public data, not a secret: it stays
                // readable so the UI can show which certificate is trusted.
                if (config.trustedCertSha256.isBlank()) {
                    prefs.remove(Keys.WEBDAV_CERT_SHA256)
                } else {
                    prefs[Keys.WEBDAV_CERT_SHA256] = config.trustedCertSha256
                }
            }
        }
    }

    /** Record that the plaintext-HTTP warning was accepted; never asked again. */
    suspend fun setWebDavHttpWarningAcknowledged() {
        context.dataStore.edit { it[Keys.WEBDAV_HTTP_ACK] = true }
    }

    /**
     * Remember (or, with an empty string, forget) the export password used by
     * manual WebDAV backups, so "Back up now" does not ask again.
     *
     * Encrypted with the Android Keystore key exactly like the server
     * password: DataStore only ever holds IV + ciphertext. A remembered
     * password is a convenience, never a security boundary — it protects the
     * uploaded file, and the device key protects it at rest.
     */
    suspend fun setWebDavBackupPassword(password: String) {
        context.dataStore.edit { prefs ->
            if (password.isEmpty()) {
                prefs.remove(Keys.WEBDAV_BACKUP_PASS_IV)
                prefs.remove(Keys.WEBDAV_BACKUP_PASS_CT)
            } else {
                val field = crypto.encrypt(password)
                prefs[Keys.WEBDAV_BACKUP_PASS_IV] = field.iv
                prefs[Keys.WEBDAV_BACKUP_PASS_CT] = field.ciphertext
            }
        }
    }

    /** The remembered WebDAV export password, or null when none is stored. */
    suspend fun getWebDavBackupPassword(): String? {
        val prefs = context.dataStore.data.first()
        val iv = prefs[Keys.WEBDAV_BACKUP_PASS_IV] ?: return null
        val ct = prefs[Keys.WEBDAV_BACKUP_PASS_CT] ?: return null
        return try {
            crypto.decrypt(CryptoManager.EncryptedField(iv, ct)).takeIf { it.isNotEmpty() }
        } catch (e: Exception) {
            // Corrupt record — fall back to asking, rather than crash.
            null
        }
    }

    /**
     * Developer-mode maintenance: re-encrypt the stored WebDAV / auto-backup
     * passwords with fresh IVs. The DataStore edit is atomic — on failure
     * nothing is written. Returns the number of fields re-encrypted.
     */
    suspend fun reencryptSecretFields(): Int {
        var touched = 0
        context.dataStore.edit { prefs ->
            for ((ivKey, ctKey) in listOf(
                Keys.WEBDAV_PASS_IV to Keys.WEBDAV_PASS_CT,
                Keys.WEBDAV_BACKUP_PASS_IV to Keys.WEBDAV_BACKUP_PASS_CT,
                Keys.AUTO_BACKUP_PASS_IV to Keys.AUTO_BACKUP_PASS_CT
            )) {
                val iv = prefs[ivKey] ?: continue
                val ct = prefs[ctKey] ?: continue
                val plain = crypto.decrypt(CryptoManager.EncryptedField(iv, ct))
                val fresh = crypto.encrypt(plain)
                prefs[ivKey] = fresh.iv
                prefs[ctKey] = fresh.ciphertext
                touched++
            }
        }
        return touched
    }

    suspend fun wipeSettings() {
        context.dataStore.edit { it.clear() }
    }
}
