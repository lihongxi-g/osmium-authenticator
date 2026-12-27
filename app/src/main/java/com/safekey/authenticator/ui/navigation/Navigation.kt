package com.safekey.authenticator.ui.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.safekey.authenticator.totp.ParsedOtpUri

/** All screens in the app. State lives in the ViewModel so rotation keeps the stack. */
sealed class Screen {
    object Accounts : Screen()
    data class AccountForm(
        val accountId: String? = null,
        val prefill: ParsedOtpUri? = null
    ) : Screen()
    data class Detail(val accountId: String) : Screen()
    object Scan : Screen()
    object Settings : Screen()
    /** Second-level settings page: everything appearance-related lives here. */
    object Appearance : Screen()
    /** Third-level page under Appearance: entry icons (visibility + icon packs). */
    object IconSettings : Screen()
    /** Full-screen icon picker for one saved account. */
    data class IconPicker(val accountId: String, val issuer: String) : Screen()
    /** Square-crop step after picking a gallery image as an account icon. */
    data class IconCrop(val accountId: String, val uri: String) : Screen()
    /** Third-level settings page: theme (design system) options. */
    object ThemeSettings : Screen()
    /** Top bar options under Appearance. */
    object TopBarBlurSettings : Screen()
    /** Third-level settings page: interface typeface (system / Lora). */
    object FontFamilySettings : Screen()
    /** Fourth-level page: licence and script coverage of the bundled fonts. */
    object FontNotes : Screen()
    /** Third-level settings page: text size (adjustable percentage). */
    object FontSettings : Screen()
    /** Third-level settings page: vibration feedback. */
    object HapticSettings : Screen()
    /** Third-level settings page: app language. */
    object LanguageSettings : Screen()
    /** Secondary settings page: which update channels to check (stable / preview). */
    object UpdateSettings : Screen()
    object TagSettings : Screen()
    /** Which accounts belong to one tag; opened from the tag list. */
    data class TagAccounts(val tagId: String) : Screen()
    object Export : Screen()
    /** Whether the user passed identity verification when entering this export screen. */
    class ExportToOthers(val identityVerified: Boolean = false) : Screen()
    object MigrationFile : Screen()
    object Import : Screen()
    /** WebDAV backup to a user-configured server on the local network. */
    object WebDav : Screen()
    /** Third-level page under WebDAV: the remembered backup (export) password. */
    object WebDavPassword : Screen()
    /** Scheduled automatic backup (WebDAV server or local storage). */
    object AutoBackup : Screen()
    /** Quick LAN transfer between nearby devices over Wi-Fi. */
    object LanTransfer : Screen()
    /**
     * Shared second-level page: the encryption strength used when a backup is
     * written (file export, WebDAV, scheduled backup). Reachable from a footer
     * row on each of those pages.
     */
    object SecurityLevel : Screen()
    /** mode: "pin" = app PIN, "destroy_pin" = self-destruct PIN */
    data class PinSetup(val mode: String) : Screen()
    /** Verify the current app PIN before a sensitive action.
     * next: change_pin | clear_pin | set_destroy_pin | change_destroy_pin
     */
    data class PinVerify(val next: String) : Screen()
    /** Share a single account as an otpauth:// QR code. */
    data class ShareQr(val accountId: String) : Screen()
    object About : Screen()
    object Manual : Screen()
    object SortOrder : Screen()
    object GoogleImport : Screen()
    /** File import from other authenticators (Aegis/2FAS/Raivo export files). */
    object FileImport : Screen()
    /** Source picker for third-party authenticator migration. */
    object ThirdPartyImport : Screen()
    /** Open-source attributions and format-source references. */
    object Attributions : Screen()
    /** Voluntarily support development (Liberapay / crypto / WeChat reward code). */
    object Donation : Screen()
    object Tags : Screen()
    /** Android device integrity report (K1 local checks + K3 key attestation). */
    object Integrity : Screen()
    /** Every runtime/special permission Osmium asks for, with live status. */
    object Permissions : Screen()
    /** Hidden developer-mode panel (English / Simplified Chinese only). */
    object Developer : Screen()
    /** Which sensitive actions still ask for identity verification. */
    object VerifySettings : Screen()
}

/**
 * Lightweight navigation stack with transition direction tracking.
 * SnapshotStateList keeps Compose recomposition working; ViewModel hosting
 * keeps it alive across configuration changes.
 */
class NavigationState(initial: Screen = Screen.Accounts) {
    private val stack = mutableStateListOf(initial)
    var direction by mutableStateOf(1) // +1 push, -1 pop
        private set

    /**
     * True when the last pop came from the swipe-back gesture: the gesture
     * container already animated both screens into place, so the navigation
     * host must swap them without running its own slide again.
     */
    var instantTransition by mutableStateOf(false)
        private set

    val current: Screen get() = stack.last()
    /** The screen a pop would reveal; null at the root. */
    val previous: Screen? get() = if (stack.size > 1) stack[stack.size - 2] else null
    val canGoBack: Boolean get() = stack.size > 1
    val size: Int get() = stack.size

    fun push(screen: Screen) {
        direction = 1
        instantTransition = false
        stack.add(screen)
    }

    fun pop(): Boolean = doPop(fromGesture = false)

    /** Pop requested by a gesture that already slid the screen away. */
    fun popFromGesture(): Boolean = doPop(fromGesture = true)

    private fun doPop(fromGesture: Boolean): Boolean {
        if (stack.size <= 1) return false
        direction = -1
        instantTransition = fromGesture
        stack.removeAt(stack.lastIndex)
        return true
    }

    /** Pop until only the root remains. */
    fun popToRoot() {
        if (stack.size <= 1) return
        direction = -1
        instantTransition = false
        while (stack.size > 1) stack.removeAt(stack.lastIndex)
    }
}

/** Screens that are unavailable while the root security restriction is active. */
fun Screen.isRootBlocked(): Boolean = when (this) {
    is Screen.WebDav, is Screen.WebDavPassword, is Screen.AutoBackup, is Screen.LanTransfer,
    is Screen.ThirdPartyImport, is Screen.GoogleImport, is Screen.FileImport, is Screen.MigrationFile -> true
    // The verification switches only weaken the app's own checks, so a
    // compromised device must not reach them at all.
    is Screen.VerifySettings -> true
    else -> false
}
