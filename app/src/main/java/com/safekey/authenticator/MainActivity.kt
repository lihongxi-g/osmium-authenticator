package com.safekey.authenticator

import android.app.KeyguardManager
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import com.safekey.authenticator.backup.AutoBackupScheduler
import com.safekey.authenticator.data.AppSettings
import com.safekey.authenticator.data.LanguagePrefs
import com.safekey.authenticator.integrity.IntegrityLevel
import com.safekey.authenticator.security.AppLog
import com.safekey.authenticator.security.BiometricState
import com.safekey.authenticator.security.classifyBiometricCode
import com.safekey.authenticator.security.IntegrityCheck
import com.safekey.authenticator.security.RootState
import com.safekey.authenticator.totp.OtpUriParser
import com.safekey.authenticator.ui.components.DialogBodyText
import com.safekey.authenticator.ui.components.SwipeBackContainer
import com.safekey.authenticator.ui.components.UpdateAvailableDialog
import com.safekey.authenticator.ui.components.WelcomeDialog
import com.safekey.authenticator.ui.components.integrityCheckTitle
import com.safekey.authenticator.ui.navigation.Screen
import com.safekey.authenticator.notify.BackupNotifier
import com.safekey.authenticator.ui.navigation.isRootBlocked
import com.safekey.authenticator.ui.screens.AboutScreen
import com.safekey.authenticator.ui.screens.AppearanceSettingsScreen
import com.safekey.authenticator.ui.screens.IconCropScreen
import com.safekey.authenticator.ui.screens.IconPickerScreen
import com.safekey.authenticator.ui.screens.IconSettingsScreen
import com.safekey.authenticator.ui.screens.FontFamilySettingsScreen
import com.safekey.authenticator.ui.screens.FontNotesScreen
import com.safekey.authenticator.ui.screens.PermissionsScreen
import com.safekey.authenticator.ui.screens.DeveloperScreen
import com.safekey.authenticator.ui.screens.AccountFormScreen
import com.safekey.authenticator.ui.screens.AccountsScreen
import com.safekey.authenticator.ui.screens.AttributionsScreen
import com.safekey.authenticator.ui.screens.DonationScreen
import com.safekey.authenticator.ui.screens.AutoBackupScreen
import com.safekey.authenticator.ui.screens.DetailScreen
import com.safekey.authenticator.ui.screens.ExportScreen
import com.safekey.authenticator.ui.screens.SecurityLevelScreen
import com.safekey.authenticator.ui.screens.ExportToOthersScreen
import com.safekey.authenticator.ui.screens.MigrationFileScreen
import com.safekey.authenticator.ui.screens.FileImportScreen
import com.safekey.authenticator.ui.screens.FontSizeSettingsScreen
import com.safekey.authenticator.ui.screens.GoogleImportScreen
import com.safekey.authenticator.ui.screens.HapticSettingsScreen
import com.safekey.authenticator.ui.screens.ImportScreen
import com.safekey.authenticator.ui.screens.IntegrityScreen
import com.safekey.authenticator.ui.screens.LanTransferScreen
import com.safekey.authenticator.ui.screens.LockScreen
import com.safekey.authenticator.ui.screens.PinSetupScreen
import com.safekey.authenticator.ui.screens.PinVerifyScreen
import com.safekey.authenticator.ui.screens.ScanScreen
import com.safekey.authenticator.ui.screens.LanguageSettingsScreen
import com.safekey.authenticator.ui.screens.SettingsScreen
import com.safekey.authenticator.ui.screens.ThemeSettingsScreen
import com.safekey.authenticator.ui.screens.TopBarBlurSettingsScreen
import com.safekey.authenticator.ui.screens.UpdateSettingsScreen
import com.safekey.authenticator.ui.screens.TagSettingsScreen
import com.safekey.authenticator.ui.screens.ThirdPartyImportScreen
import com.safekey.authenticator.ui.screens.TagAccountsScreen
import com.safekey.authenticator.ui.screens.TagsScreen
import com.safekey.authenticator.ui.screens.ShareQrScreen
import com.safekey.authenticator.ui.screens.SortOrderScreen
import com.safekey.authenticator.ui.screens.ManualScreen
import com.safekey.authenticator.ui.screens.WebDavPasswordScreen
import com.safekey.authenticator.ui.screens.WebDavScreen
import com.safekey.authenticator.ui.screens.VerifySettingsScreen
import com.safekey.authenticator.ui.theme.LiterataFonts
import com.safekey.authenticator.ui.theme.SafeKeyTheme
import com.safekey.authenticator.ui.theme.usesLiterata
import com.safekey.authenticator.update.UpdateChecker
import com.safekey.authenticator.update.UpdateInfo
import com.safekey.authenticator.update.UpdateResult
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : FragmentActivity() {

    private val vm: MainViewModel by viewModels()

    // Anti-repackaging: a foreign signer is a warning, not a wall. F-Droid
    // publishes its own signed build and anyone may rebuild the GPL source, so
    // a mismatch shows a notice the user must acknowledge before the UI opens
    // (see [TamperedScreen]) instead of refusing to run.
    private var tampered by mutableStateOf(false)
    private var tamperAcknowledged by mutableStateOf(false)

    // Update-check state: silent GitHub query on open, one dialog. The dialog
    // also carries the release notes the same request returns.
    private var pendingUpdate by mutableStateOf<UpdateInfo?>(null)
    private var updateCheckInFlight = false

    // A notification tap asking for the auto-backup page. Held until the app's
    // own gate has been passed and, when the user enabled it, until identity has
    // been verified once more — that page can change the backup password.
    private var notificationEntry by mutableStateOf(false)
    private var entryAuthPending by mutableStateOf(false)
    private var entryPinMode by mutableStateOf(false)

    // ------------------------------------------------------------ lifecycle

    override fun attachBaseContext(newBase: Context) {
        val locale = LanguagePrefs.localeFor(newBase)
        // Locale.setDefault outlives the Activity; reset it when returning to
        // "follow system" so dates and other locale-aware formatting follow it.
        Locale.setDefault(locale ?: LanguagePrefs.systemLocale())
        super.attachBaseContext(LanguagePrefs.localizedContext(newBase, locale))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Warm the bundled Literata faces off the main thread before any frame
        // can need them (see LiterataFonts). Chinese and Arabic use the system face.
        if (!LanguagePrefs.isChinese(this) && !LanguagePrefs.isArabic(this)) LiterataFonts.preload(this)
        // Anti-repackaging: flag a re-signed APK. The notice blocks the UI
        // until the user acknowledges it — never a silent continue.
        tampered = IntegrityCheck.isTampered(this)
        // A notification tap names the screen to open. It is only honoured after
        // the gate below (biometric / PIN) has been passed.
        handleIntentScreen(intent)

        // Block screenshots and the recents thumbnail — no secrets leak.
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        enableEdgeToEdge()

        setContent {
            val settings by vm.settings.collectAsState()
            // The XML theme's windowLightStatusBar follows the *system* night
            // mode, but the app can be forced to light or dark. Without this
            // the status/navigation bar icons keep the system's contrast: dark
            // icons on a dark app (invisible) or light icons on a light one.
            val appDarkTheme = when (settings.themeMode) {
                AppSettings.THEME_LIGHT -> false
                AppSettings.THEME_DARK -> true
                else -> isSystemInDarkTheme()
            }
            LaunchedEffect(appDarkTheme) {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !appDarkTheme
                    isAppearanceLightNavigationBars = !appDarkTheme
                }
                // Three-button navigation: the system otherwise paints a
                // translucent scrim behind the nav bar, which reads as a
                // white/black strip that does not match the app background.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                }
            }
            val gate by vm.appGate.collectAsState()
            val destroyed by vm.destroyed.collectAsState()
            val context = LocalContext.current
            // Literata has no Chinese or Arabic glyphs. For Arabic, use the
            // system face without overwriting the font saved for other locales.
            val chineseUi = LanguagePrefs.isChinese(context)
            val effectiveFontFamily = if (chineseUi || LanguagePrefs.isArabic(context)) {
                AppSettings.FONT_FAMILY_SYSTEM
            } else {
                settings.fontFamily
            }
            // The bundled Literata faces are resolved on a background thread
            // (see LiterataFonts). Until that finishes, render nothing rather
            // than let a Text parse a 0.5-0.95 MB TTF on the main thread in the
            // middle of a frame (the first frame of a page transition).
            val literataReady by LiterataFonts.ready.collectAsState()
            val literataPending = usesLiterata(effectiveFontFamily) && !literataReady
            // Signature mismatch keeps the UI closed until acknowledged.
            val tamperBlocked = tampered && !tamperAcknowledged
            val canShowMain = settings.loaded && gate.isOpen && !destroyed &&
                !tamperBlocked && !literataPending
            val toast by vm.toast.collectAsState()
            val integrityNotice by vm.integrityNotice.collectAsState()
            val biometric by vm.biometricState.collectAsState()
            // "This device has no biometric credential at all" — the only
            // case where the app suggests setting an app PIN instead of
            // gating. A momentarily unusable sensor is NOT that case.
            val noBiometricCredential = biometric == BiometricState.NO_CREDENTIAL
            val pinSet by vm.localPinSet.collectAsState()
            val foregroundTick by vm.foregroundTick.collectAsState()
            var pinReminderVisible by remember { mutableStateOf(false) }

            // No fingerprint/face on this device: ask for an app PIN. The prompt
            // repeats on every app open unless the user ticks "don't remind me".
            LaunchedEffect(foregroundTick, noBiometricCredential, pinSet, settings.pinReminderSilenced) {
                if (noBiometricCredential && !pinSet && !settings.pinReminderSilenced) {
                    pinReminderVisible = true
                }
            }
            // A notification tap asks for the auto-backup page. Resolved here
            // rather than in handleIntentScreen because it depends on settings
            // that are still loading at onCreate time: the page opens once the
            // app's own gate has been passed, and — when the user asked for it —
            // only after a separate identity check, since it can change the
            // backup password.
            LaunchedEffect(
                notificationEntry, canShowMain,
                settings.autoBackupNotifyRequireAuth, settings.gateOnOpen, pinSet
            ) {
                if (!notificationEntry || !canShowMain) return@LaunchedEffect
                notificationEntry = false
                // "Verify on open" has just verified this very entry; a second
                // prompt back to back is what makes people switch protection off.
                // With no biometric, no screen lock and no app PIN there is
                // nothing to ask for, so the page opens instead of dead-ending.
                val canVerify = canAuthenticateBiometric() || isDeviceSecure() || pinSet
                if (settings.autoBackupNotifyRequireAuth && !settings.gateOnOpen && canVerify) {
                    entryAuthPending = true
                } else if (vm.nav.current != Screen.AutoBackup) {
                    vm.nav.push(Screen.AutoBackup)
                }
            }
            // Keep these UI holders above the lock gate and AnimatedContent.
            // Navigating to a child route, or briefly showing the lock screen,
            // must not reset the user's home/settings scroll positions.
            val accountsListState = rememberLazyListState()
            val accountTagRowState = rememberScrollState()
            val settingsScrollState = rememberScrollState()
            // Per-screen state (e.g. a half-filled manual-add form) survives the
            // gate overlay: the lock gate replaces the whole nav host, which
            // used to wipe everything the user had typed.
            val screenStateHolder = rememberSaveableStateHolder()

            // Make that decision stick: revert the stored choice once, so the
            // font comes back the way the user left it only after changing the
            // language back.
            LaunchedEffect(chineseUi, settings.fontFamily) {
                if (chineseUi && settings.fontFamily != AppSettings.FONT_FAMILY_SYSTEM) {
                    vm.setFontFamily(AppSettings.FONT_FAMILY_SYSTEM)
                }
            }

            SafeKeyTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor,
                fontScaleEnabled = settings.fontScaleEnabled,
                fontScalePercent = settings.fontScalePercent,
                fontFamily = effectiveFontFamily,
                fontWeightBody = settings.fontWeightBody,
                hapticEnabled = settings.hapticEnabled,
                hapticIntensityPercent = settings.hapticIntensityPercent,
                topBarBlur = settings.topBarBlur,
                topBarBlurRadiusDp = settings.topBarBlurRadiusDp
            ) {
                // Screenshot policy follows the user setting (default: blocked).
                LaunchedEffect(settings.allowScreenshots) {
                    if (settings.allowScreenshots) {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        AppLog.d("screenshots enabled by user")
                    } else {
                        window.setFlags(
                            WindowManager.LayoutParams.FLAG_SECURE,
                            WindowManager.LayoutParams.FLAG_SECURE
                        )
                        AppLog.d("screenshots blocked (default)")
                    }
                }
                // The window background follows the app theme (not just the
                // system dark mode) — otherwise dark theme pages flash white
                // during transitions and gates show white-on-white text.
                val view = LocalView.current
                if (!view.isInEditMode) {
                    val background = MaterialTheme.colorScheme.background
                    SideEffect {
                        view.setBackgroundColor(background.toArgb())
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    when {
                        // Nothing is drawn while the Literata faces are still
                        // being resolved: any Text here would resolve them on
                        // this (main) thread and stall the frame.
                        literataPending -> Unit
                        tamperBlocked -> TamperedScreen(
                            onContinue = { tamperAcknowledged = true }
                        )
                        destroyed -> DestroyedScreen()
                        !gate.ready -> Unit
                        gate.pinRequired -> PinGate()
                        gate.locked -> LockGate()
                        canShowMain -> MainNavHost(
                            accountsListState = accountsListState,
                            accountTagRowState = accountTagRowState,
                            settingsScrollState = settingsScrollState,
                            screenStateHolder = screenStateHolder
                        )
                    }
                    // Identity check for a page opened from a notification. It
                    // sits above the real UI, so no part of that page is visible
                    // before it passes.
                    if (entryAuthPending && canShowMain) {
                        if (entryPinMode) {
                            val entryPinError by vm.pinError.collectAsState()
                            PinVerifyScreen(
                                title = stringResource(R.string.pin_verify_title),
                                subtitle = stringResource(R.string.pin_verify_subtitle),
                                error = entryPinError,
                                remainingAttempts = vm.remainingAttempts(),
                                onVerify = { pin ->
                                    if (vm.onPinEntered(pin)) {
                                        finishNotificationEntry()
                                    } else {
                                        vm.checkSelfDestructPin(pin)
                                    }
                                },
                                onCancel = { entryPinMode = false }
                            )
                        } else {
                            NotificationEntryAuthDialog(
                                canBiometric = canAuthenticateBiometric(),
                                canCredential = isDeviceSecure(),
                                hasPin = pinSet,
                                onBiometric = {
                                    launchBiometric(
                                        onSuccess = { finishNotificationEntry() },
                                        onCancelled = { entryAuthPending = false },
                                        onError = { msg ->
                                            vm.showToast(msg)
                                            entryAuthPending = false
                                        }
                                    )
                                },
                                onCredential = {
                                    launchCredential(
                                        onSuccess = { finishNotificationEntry() },
                                        onCancelled = { entryAuthPending = false },
                                        onError = { msg ->
                                            vm.showToast(msg)
                                            entryAuthPending = false
                                        }
                                    )
                                },
                                onPin = { entryPinMode = true },
                                onCancel = { entryAuthPending = false }
                            )
                        }
                    }
                    // Welcome, once per version, above everything else: the two
                    // update channels are asked here instead of three menus
                    // deep, and a fresh install learns where the project lives.
                    val firstEverWelcome = settings.welcomeShownVersion.isEmpty()
                    val showWelcome = canShowMain &&
                        settings.welcomeShownVersion != BuildConfig.VERSION_NAME
                    if (showWelcome) {
                        WelcomeDialog(
                            // Fresh install: stable on (the user agrees here,
                            // rather than discovering a setting later), preview
                            // off — a test build must never arrive uninvited.
                            // Upgrading: keep exactly what the user last chose.
                            initialStable = if (firstEverWelcome) true else settings.autoCheckUpdates,
                            initialPreview = if (firstEverWelcome) false else settings.checkPreviewUpdates,
                            onOpenUrl = { url -> openExternalUrl(url) },
                            onFinish = { stable, preview -> vm.completeWelcome(stable, preview) }
                        )
                    }
                    // Update notification only over the unlocked main UI, and
                    // never stacked on top of the welcome dialog.
                    val update = pendingUpdate
                    if (update != null && canShowMain && !showWelcome) {
                        UpdateAvailableDialog(
                            tag = update.tag,
                            notes = update.notes,
                            url = update.url,
                            onOpenReleasePage = { url ->
                                pendingUpdate = null
                                try {
                                    startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                    )
                                } catch (_: Exception) {
                                    vm.showToast(getString(R.string.no_browser))
                                }
                            },
                            onDismiss = { pendingUpdate = null }
                        )
                    }
                    val showPinReminder = pinReminderVisible && noBiometricCredential && !pinSet &&
                        !settings.pinReminderSilenced && canShowMain
                    if (showPinReminder) {
                        PinReminderDialog(
                            onSetup = {
                                pinReminderVisible = false
                                vm.nav.push(Screen.PinSetup("pin"))
                            },
                            onDismiss = { silence ->
                                pinReminderVisible = false
                                if (silence) vm.setPinReminderSilenced(true)
                            }
                        )
                    }
                    // Enter-app integrity reminder (L2/L3), debounced in the
                    // ViewModel; suppressed while the restriction is lifted.
                    val notice = integrityNotice
                    if (notice != null && canShowMain) {
                        IntegrityNoticeDialog(
                            notice = notice,
                            onViewReport = {
                                vm.dismissIntegrityNotice()
                                vm.nav.push(Screen.Integrity)
                            },
                            onDismiss = { vm.dismissIntegrityNotice() }
                        )
                    }
                }
            }

            LaunchedEffect(toast) {
                toast?.let {
                    Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
                    vm.clearToast()
                }
            }

            // Auto-backup schedule maintenance: runs once the real settings
            // load (NOT in onStart — at that point the DataStore flow may
            // still carry the defaults, which silently skipped the ensure).
            LaunchedEffect(
                settings.autoBackupEnabled,
                settings.autoBackupHour,
                settings.autoBackupMinute,
                settings.autoBackupIntervalDays
            ) {
                if (settings.autoBackupEnabled && !destroyed) {
                    AutoBackupScheduler.ensureScheduled(this@MainActivity, settings)
                    // If a scheduled run was frozen overnight (OEM battery
                    // policies) or the system scheduler never executed it, run
                    // one now in-process instead of waiting for the system.
                    vm.catchUpAutoBackupIfDue()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntentScreen(intent)
    }

    /**
     * Apply a screen requested from outside the UI (a notification tap).
     *
     * Only records the request: [notificationEntry] is resolved inside the
     * composition, because at this point the settings have not been read yet —
     * and both the lock gate and the optional identity check depend on them.
     * The page can change the backup password, so it is never pushed straight
     * from an intent.
     *
     * The extra is cleared so a recreated activity cannot queue it twice.
     */
    private fun handleIntentScreen(intent: Intent?) {
        if (intent?.getStringExtra(BackupNotifier.EXTRA_OPEN_SCREEN) ==
            BackupNotifier.SCREEN_AUTO_BACKUP
        ) {
            intent.removeExtra(BackupNotifier.EXTRA_OPEN_SCREEN)
            notificationEntry = true
        }
    }

    /** Every identity check for a notification-opened page ends here. */
    private fun finishNotificationEntry() {
        entryAuthPending = false
        entryPinMode = false
        if (vm.nav.current != Screen.AutoBackup) vm.nav.push(Screen.AutoBackup)
    }

    override fun onStart() {
        super.onStart()
        vm.setBiometricState(biometricState())
        vm.onAppForeground()
        maybeCheckForUpdate()
        // Legal documents are fetched only when the user opens them (About).
        // The startup scan feeds the integrity screen, the enter-app reminder
        // and the root-hardening overlay. With the feature hidden in developer
        // mode it must not run behind the user's back either: it stays off
        // until they run the check by hand (developer mode → run root check).
        if (AppSettings.HIDDEN_FEATURE_INTEGRITY !in vm.settings.value.devHiddenFeatures) {
            lifecycleScope.launch { RootState.refresh(applicationContext) }
        }
    }

    override fun onStop() {
        super.onStop()
        // The system biometric prompt dies when the activity stops — on some
        // OEM builds (ColorOS) it dies WITHOUT any callback, which would
        // leave promptInFlight stuck forever and block every future prompt
        // ("can't unlock with fingerprint/password, only PIN" bug).
        // Release the guard explicitly here.
        if (promptInFlight) {
            promptSeq++ // invalidate the 30s watchdog
            promptInFlight = false
            try {
                activePrompt?.cancelAuthentication()
            } catch (_: Exception) {
            }
            activePrompt = null
            restoreSecureFlag()
            AppLog.d("onStop: biometric prompt guard released")
        }
        vm.onAppBackground()
    }

    // ------------------------------------------------------------ tamper

    /**
     * Shown when the APK signature is not the official one. A warning, not a
     * wall: F-Droid publishes a re-signed build and anyone may rebuild the GPL
     * source, so the user can continue after acknowledging the notice.
     */
    @Composable
    private fun TamperedScreen(onContinue: () -> Unit) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.tampered_title)) },
            text = { DialogBodyText(stringResource(R.string.tampered_message)) },
            confirmButton = {
                TextButton(onClick = onContinue) {
                    Text(stringResource(R.string.tampered_continue))
                }
            },
            dismissButton = {
                TextButton(onClick = { finishAffinity() }) {
                    Text(stringResource(R.string.tampered_exit))
                }
            }
        )
    }

    @Composable
    private fun ExportToOthersRoute(screen: Screen.ExportToOthers) {
        val settings by vm.settings.collectAsState()
        var showMethods by remember { mutableStateOf(false) }
        var pinMode by remember { mutableStateOf(false) }
        var pinError by remember { mutableStateOf<String?>(null) }
        fun verified() {
            if (vm.nav.current === screen && !vm.rootRestricted.value) {
                vm.nav.push(Screen.MigrationFile)
            }
        }
        ExportToOthersScreen(
            vm = vm,
            onEncryptedMigration = if ("import" !in settings.devHiddenFeatures) {
                { if (screen.identityVerified) verified() else showMethods = true }
            } else null,
            onDone = { vm.nav.pop() },
            onBack = { vm.nav.pop() },
        )
        if (showMethods) {
            val biometric = canAuthenticateBiometric()
            val credential = isDeviceSecure()
            val pin = vm.hasLocalPin()
            if (biometric || credential || pin) {
                NotificationEntryAuthDialog(
                    canBiometric = biometric,
                    canCredential = credential,
                    hasPin = pin,
                    onBiometric = {
                        showMethods = false
                        launchBiometric(::verified, {}, { vm.showToast(it) })
                    },
                    onCredential = {
                        showMethods = false
                        launchCredential(::verified, {}, { vm.showToast(it) })
                    },
                    onPin = { showMethods = false; pinMode = true; pinError = null },
                    onCancel = { showMethods = false },
                )
            } else {
                AlertDialog(
                    onDismissRequest = { showMethods = false },
                    title = { Text(stringResource(R.string.verify_no_method_title)) },
                    text = { Text(stringResource(R.string.verify_no_method_message)) },
                    confirmButton = { TextButton(onClick = { showMethods = false }) { Text(stringResource(R.string.close)) } },
                )
            }
        }
        if (pinMode) {
            PinVerifyScreen(
                title = stringResource(R.string.pin_verify_title),
                subtitle = stringResource(R.string.pin_verify_subtitle),
                error = pinError,
                remainingAttempts = vm.remainingAttempts(),
                onVerify = { pin ->
                    if (vm.onPinEntered(pin)) {
                        pinMode = false
                        verified()
                    } else {
                        pinError = getString(R.string.pin_wrong)
                        vm.checkSelfDestructPin(pin)
                    }
                },
                onCancel = { pinMode = false },
            )
        }
    }

    // ------------------------------------------------------------ PIN gate

    /**
     * Identity check before a notification-opened page is shown. Offers exactly
     * what the settings screen offers for its own protected entries —
     * fingerprint, the lock-screen password and the app PIN — and only the ones
     * this device can actually do right now.
     */
    @Composable
    private fun NotificationEntryAuthDialog(
        canBiometric: Boolean,
        canCredential: Boolean,
        hasPin: Boolean,
        onBiometric: () -> Unit,
        onCredential: () -> Unit,
        onPin: () -> Unit,
        onCancel: () -> Unit
    ) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.verify_title)) },
            text = {
                Column {
                    if (canBiometric) {
                        TextButton(onClick = onBiometric) {
                            Text(stringResource(R.string.verify_biometric))
                        }
                    }
                    if (canCredential) {
                        TextButton(onClick = onCredential) {
                            Text(stringResource(R.string.verify_credential))
                        }
                    }
                    if (hasPin) {
                        TextButton(onClick = onPin) {
                            Text(stringResource(R.string.verify_pin))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onCancel) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    @Composable
    private fun PinGate() {
        val error by vm.pinError.collectAsState()
        val attempts = vm.remainingAttempts()

        PinVerifyScreen(
            title = stringResource(R.string.pin_verify_title),
            subtitle = stringResource(R.string.pin_verify_subtitle),
            error = error,
            remainingAttempts = attempts,
            onVerify = { pin ->
                if (!vm.onPinEntered(pin)) {
                    // Wrong PIN — the self-destruct PIN destroys all data
                    vm.checkSelfDestructPin(pin)
                } else {
                    // A correct PIN is a complete unlock here. Without this the
                    // `locked` flag stayed true (it starts true and every
                    // background sets it), so the biometric LockGate appeared
                    // right after the PIN and asked for a second verification.
                    vm.unlock()
                }
            },
            onCancel = null // periodic verification cannot be skipped while required
        )
    }


    @Composable
    private fun DestroyedScreen() {
        Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = stringResource(R.string.destroyed_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.destroyed_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    // ------------------------------------------------------------ lock gate

    @Composable
    private fun LockGate() {
        var errorMessage by remember { mutableStateOf<String?>(null) }
        // No usable biometrics right now: the only way through is the app PIN,
        // so open straight on the PIN pad instead of the "unlock" button
        // screen, whose biometric call can only fail ("biometric unavailable").
        var pinMode by remember {
            mutableStateOf(biometricState() != BiometricState.AVAILABLE && vm.hasLocalPin())
        }
        val context = LocalContext.current

        if (pinMode) {
            // Osmium PIN entry inside the biometric gate — correct PIN passes,
            // and the self-destruct PIN (if armed) still triggers destruction.
            val attempts = vm.remainingAttempts()
            // A wrong PIN puts its message in vm.pinError; without collecting
            // it here this pad stayed silent, and the user could not tell a
            // wrong PIN from a dead button while blind retries counted toward
            // the self-destruct threshold.
            val pinError by vm.pinError.collectAsState()
            PinVerifyScreen(
                title = stringResource(R.string.pin_verify_title),
                subtitle = stringResource(R.string.pin_verify_subtitle),
                error = errorMessage ?: pinError,
                remainingAttempts = attempts,
                onVerify = { pin ->
                    errorMessage = null
                    if (vm.onPinEntered(pin)) {
                        // correct PIN passes the biometric gate too
                        vm.unlock()
                    } else {
                        vm.checkSelfDestructPin(pin)
                    }
                },
                onCancel = {
                    pinMode = false
                    errorMessage = null
                }
            )
        } else {
            LockScreen(
                errorMessage = errorMessage,
                onUnlock = {
                    errorMessage = null
                    // Re-query the sensor: a lockout or a busy sensor clears on
                    // its own, so the button may work now even though the
                    // screen was drawn while it did not.
                    val state = biometricState()
                    vm.setBiometricState(state)
                    if (state == BiometricState.AVAILABLE) {
                        launchBiometric(
                            onSuccess = { vm.unlock() },
                            onCancelled = { errorMessage = context.getString(R.string.lock_cancelled) },
                            onError = { msg -> errorMessage = msg }
                        )
                    } else if (state == BiometricState.UNAVAILABLE) {
                        errorMessage = context.getString(R.string.biometric_temporarily_unavailable)
                    } else {
                        errorMessage = context.getString(R.string.biometric_unavailable)
                    }
                },
                onUsePassword = {
                    errorMessage = null
                    launchCredential(
                        onSuccess = { vm.unlock() },
                        onCancelled = { errorMessage = context.getString(R.string.lock_cancelled) },
                        onError = { msg -> errorMessage = msg }
                    )
                },
                onUsePin = {
                    errorMessage = null
                    if (vm.hasLocalPin()) {
                        pinMode = true
                    } else {
                        errorMessage = context.getString(R.string.pin_not_set)
                    }
                }
            )

            // Attempt unlock automatically once the gate appears — only when
            // the activity is fully RESUMED, otherwise the prompt can die
            // without a callback on some OEM builds. While biometrics are
            // temporarily unusable (sensor busy, lockout after failed tries)
            // the gate stays CLOSED and the state is re-checked until the
            // sensor is back: that state must never open the app, and the lock
            // screen keeps offering the system password/PIN meanwhile.
            // Keyed on the foreground tick as well as on first composition:
            // coming back to the app re-runs the poll, and the loop itself
            // stops as soon as the activity is no longer RESUMED, so it cannot
            // keep querying the sensor in the background.
            val foregroundTick by vm.foregroundTick.collectAsState()
            LaunchedEffect(foregroundTick) {
                delay(400)
                while (true) {
                    if (!lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) break
                    val state = biometricState()
                    vm.setBiometricState(state)
                    if (state == BiometricState.AVAILABLE) {
                        if (vm.appGate.value.locked) {
                            launchBiometric(
                                onSuccess = { vm.unlock() },
                                onCancelled = { errorMessage = context.getString(R.string.lock_cancelled) },
                                onError = { msg -> errorMessage = msg }
                            )
                        }
                        break
                    }
                    if (state == BiometricState.NO_CREDENTIAL) {
                        if (vm.hasLocalPin()) {
                            pinMode = true
                        } else {
                            errorMessage = context.getString(R.string.biometric_unavailable)
                        }
                        break
                    }
                    // UNAVAILABLE — keep waiting on the lock screen.
                    if (!vm.appGate.value.locked) break
                    errorMessage = context.getString(R.string.biometric_temporarily_unavailable)
                    delay(2_000)
                }
            }
        }
    }

    private fun canAuthenticateBiometric(): Boolean =
        biometricState() == BiometricState.AVAILABLE

    /**
     * What this device can do about biometric auth right now.
     *
     * Only "no hardware" and "nothing enrolled" mean the device has no
     * biometric credential to offer — every other failure (sensor busy,
     * temporary lockout after failed attempts, a pending security update,
     * status unknown) means "has biometrics, unusable at the moment", and the
     * gate must stay closed for those (F-Droid reviewer report: the gate used
     * to open in exactly that state).
     */
    private fun biometricState(): BiometricState = classifyBiometricCode(
        if (Build.VERSION.SDK_INT >= 29) {
            BiometricManager.from(this).canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG
            )
        } else {
            // androidx fallback path (FingerprintManager) for Android 8/9
            BiometricManager.from(this).canAuthenticate()
        }
    )


    private fun canAuthenticateAny(): Boolean =
        if (Build.VERSION.SDK_INT >= 29) {
            BiometricManager.from(this).canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            ) == BiometricManager.BIOMETRIC_SUCCESS
        } else {
            canAuthenticateBiometric() || isDeviceSecure()
        }

    private fun isDeviceSecure(): Boolean =
        getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true

    // ------------------------------------------------------- biometric core

    private var promptInFlight = false
    private var promptSeq = 0
    private var activePrompt: BiometricPrompt? = null
    private var promptStartedAt = 0L
    private val promptTimeoutHandler = android.os.Handler(android.os.Looper.getMainLooper())

    /**
     * Fingerprint / face prompt (BIOMETRIC_STRONG only).
     *
     * Two Android 14+ rules that older androidx.biometric versions violate
     * (and why the prompt kept failing on ColorOS 15):
     * 1. NEVER call setNegativeButtonText when DEVICE_CREDENTIAL is allowed.
     * 2. Separate prompts per authenticator type — credential fallback gets
     *    its own prompt (launchCredential below).
     */
    private fun launchBiometric(
        onSuccess: () -> Unit,
        onCancelled: () -> Unit,
        onError: (String) -> Unit
    ) = launchPrompt(
        authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG,
        onSuccess = onSuccess,
        onCancelled = onCancelled,
        onError = onError
    )

    /** Lock-screen PIN / password / pattern prompt (DEVICE_CREDENTIAL). */
    private fun launchCredential(
        onSuccess: () -> Unit,
        onCancelled: () -> Unit,
        onError: (String) -> Unit
    ) = launchPrompt(
        authenticators = BiometricManager.Authenticators.DEVICE_CREDENTIAL,
        onSuccess = onSuccess,
        onCancelled = onCancelled,
        onError = onError
    )

    /**
     * Official androidx.biometric rules (PromptInfo.Builder reference):
     * - setNegativeButtonText is REQUIRED for biometric-only prompts; the
     *   library throws IllegalArgumentException("Negative text must be set and
     *   non-empty") otherwise.
     * - setNegativeButtonText is FORBIDDEN when DEVICE_CREDENTIAL is allowed.
     * - DEVICE_CREDENTIAL alone is unsupported before API 30 (use
     *   setDeviceCredentialAllowed there instead).
     */
    private fun launchPrompt(
        authenticators: Int,
        onSuccess: () -> Unit,
        onCancelled: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (promptInFlight) {
            // Stale-guard self-heal: if the previous prompt has been hanging
            // for more than 8 seconds without any callback (OEM prompt death),
            // force-reset and let this new request through.
            if (System.currentTimeMillis() - promptStartedAt > 8_000) {
                AppLog.d("stale prompt detected — forcing reset")
                promptSeq++
                promptInFlight = false
                try {
                    activePrompt?.cancelAuthentication()
                } catch (_: Exception) {
                }
                activePrompt = null
            } else {
                AppLog.d("prompt skipped: another prompt in flight")
                return
            }
        }
        promptInFlight = true
        val seq = ++promptSeq
        // Safety net: if the system prompt hangs without any callback the
        // guard would block every future attempt — force-reset after 30s.
        promptTimeoutHandler.postDelayed({
            if (promptSeq == seq && promptInFlight) {
                promptInFlight = false
                restoreSecureFlag()
                AppLog.d("prompt timeout — guard reset")
            }
        }, 30_000)
        try {
            // A window with FLAG_SECURE can block the system prompt on some
            // Android 14+ builds — clear it for the prompt's lifetime.
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            AppLog.d("launch prompt: authenticators=$authenticators")
            val callback = object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    promptSeq++
                    promptInFlight = false
                    activePrompt = null
                    restoreSecureFlag()
                    AppLog.d("prompt SUCCESS type=${result.authenticationType}")
                    vm.onBiometricSucceeded()
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    promptSeq++
                    promptInFlight = false
                    activePrompt = null
                    restoreSecureFlag()
                    AppLog.d("prompt ERROR $errorCode: $errString")
                    when (errorCode) {
                        BiometricPrompt.ERROR_CANCELED,
                        BiometricPrompt.ERROR_USER_CANCELED,
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON -> onCancelled()
                        else -> onError(errString.toString())
                    }
                }

                override fun onAuthenticationFailed() {
                    // Counts toward the system lockout and the self-destruct
                    // fail counter; UI stays on the gate.
                    AppLog.d("prompt FAILED (mismatch)")
                    vm.onBiometricFailed()
                }
            }
            // ALWAYS create a fresh prompt instance: BiometricPrompt binds its
            // callback at construction time, so reusing one instance would
            // keep calling the FIRST launch's callbacks forever (the
            // "tap does nothing" bug).
            val prompt = BiometricPrompt(
                this,
                ContextCompat.getMainExecutor(this),
                callback
            )
            activePrompt = prompt
            promptStartedAt = System.currentTimeMillis()

            val builder = BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.biometric_prompt_title))
                .setSubtitle(getString(R.string.biometric_prompt_subtitle))
            if (authenticators == BiometricManager.Authenticators.DEVICE_CREDENTIAL) {
                if (Build.VERSION.SDK_INT >= 30) {
                    builder.setAllowedAuthenticators(authenticators)
                } else {
                    // Pre-Android 11 path for lock-screen credential
                    @Suppress("DEPRECATION")
                    builder.setDeviceCredentialAllowed(true)
                }
            } else {
                builder.setAllowedAuthenticators(authenticators)
                // Required for biometric-only prompts per the reference docs.
                builder.setNegativeButtonText(getString(R.string.cancel))
            }
            prompt.authenticate(builder.build())
        } catch (e: Exception) {
            promptSeq++
            promptInFlight = false
            restoreSecureFlag()
            AppLog.d("prompt EXCEPTION: ${e.javaClass.simpleName}: ${e.message}")
            onError(e.message ?: "Biometric error")
        }
    }

    private fun restoreSecureFlag() {
        // respect the user's screenshot preference when restoring after a
        // biometric prompt (which temporarily clears the flag)
        if (!vm.settings.value.allowScreenshots) {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
            )
        }
    }

    // --------------------------------------------------------- update check

    /** Minimum gap between checks (GitHub's unauthenticated rate limit is
     *  60 requests/hour per IP; the user asked for a check on every app
     *  open, so a short invisible floor prevents 429 storms). */
    private var updateCheckCooldownUntil = 0L

    /**
     * Silent check against the GitHub releases API, run in the background
     * every time the app comes to the foreground — but only for the channels
     * the user enabled in Settings → update checks (stable and/or preview;
     * both off means no request at all). Failures stay silent; a found update
     * sets [pendingUpdate], which the Compose tree shows as a dialog over
     * the unlocked main UI.
     */
    private fun maybeCheckForUpdate() {
        if (updateCheckInFlight ||
            (tampered && !tamperAcknowledged) ||
            vm.destroyed.value
        ) return
        val now = System.currentTimeMillis()
        if (now < updateCheckCooldownUntil) return
        updateCheckCooldownUntil = now + 60_000L
        updateCheckInFlight = true
        lifecycleScope.launch {
            try {
                // Wait for the stored settings. The StateFlow starts at
                // AppSettings() defaults (both channels off) and a cold start
                // reaches onStart before the first DataStore read lands, so
                // reading `value` here saw "off" and skipped the check on every
                // first launch — the app then only checked on the *next*
                // onStart, after the user had been to the background and back.
                val settings = try {
                    vm.settings.first { it.loaded }
                } catch (_: Exception) {
                    // A failed settings read must not crash the app from a
                    // background nicety like this one.
                    return@launch
                }
                val checkStable = settings.autoCheckUpdates
                val checkPreview = settings.checkPreviewUpdates
                if (!checkStable && !checkPreview) return@launch
                val result = withContext(Dispatchers.IO) {
                    UpdateChecker.check(includeStable = checkStable, includePreview = checkPreview)
                }
                when (result) {
                    is UpdateResult.Found -> pendingUpdate = result.info
                    // Silent when the installed build is current. A failed
                    // check says so out loud: "nothing happened" is otherwise
                    // indistinguishable from "you are up to date", which is how
                    // a blocked API stayed invisible for several releases.
                    UpdateResult.Failed -> {
                        AppLog.d("update check: FAILED (github and website both unusable)")
                        vm.showToast(getString(R.string.update_check_failed))
                    }
                    UpdateResult.UpToDate -> Unit
                }
            } finally {
                updateCheckInFlight = false
            }
        }
    }

    /** Opens a link in whatever browser the device has; failure is a toast. */
    private fun openExternalUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            vm.showToast(getString(R.string.no_browser))
        }
    }

    // --------------------------------------------------------- legal docs
    //
    // The Terms of Use / Privacy Policy are fetched on demand by the About
    // screen (see AboutScreen's LaunchedEffect), never at app start: the app
    // makes no request until the user opens a document.

/**
 * Suggestion to set an app PIN on a device without fingerprint/face unlock.
 * The reminder returns on the next app open unless the checkbox is ticked.
 */
@Composable
private fun PinReminderDialog(
    onSetup: () -> Unit,
    onDismiss: (silence: Boolean) -> Unit
) {
    var silence by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.app_pin_setup)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.pin_reminder_body))
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { silence = !silence }
                ) {
                    Checkbox(checked = silence, onCheckedChange = { silence = it })
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.pin_reminder_never),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSetup) {
                Text(stringResource(R.string.pin_setup_title))
            }
        },
        dismissButton = {
            TextButton(onClick = { onDismiss(silence) }) {
                Text(stringResource(R.string.update_later))
            }
        }
    )
}

@Composable
private fun IntegrityNoticeDialog(
    notice: IntegrityNotice,
    onViewReport: () -> Unit,
    onDismiss: () -> Unit
) {
    val compromised = notice.level == IntegrityLevel.COMPROMISED
    val reasons = notice.hitIds.map { integrityCheckTitle(it) }.take(3).joinToString(", ")
    AlertDialog(
        onDismissRequest = {},
        title = {
            Text(
                stringResource(
                    if (compromised) R.string.integrity_dialog_title_alert
                    else R.string.integrity_dialog_title_warn
                )
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    stringResource(
                        if (compromised) R.string.integrity_dialog_body_alert
                        else R.string.integrity_dialog_body_warn
                    )
                )
                if (reasons.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.integrity_dialog_reasons, reasons),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onViewReport) {
                Text(stringResource(R.string.integrity_dialog_view_report))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.integrity_dialog_dismiss))
            }
        }
    )
}

    // ------------------------------------------------------------ nav host

    @Composable
    private fun CurrentPinVerifyRoute(next: String) {
        var error by remember { mutableStateOf<String?>(null) }
        PinVerifyScreen(
            title = stringResource(R.string.pin_verify_title),
            subtitle = stringResource(R.string.pin_current_hint),
            error = error,
            remainingAttempts = null,
            onVerify = { pin ->
                // onPinEntered (not verifyLocalPin) so wrong attempts count
                // toward the self-destruct threshold here too.
                if (vm.onPinEntered(pin)) {
                    vm.nav.pop()
                    when (next) {
                        "change_pin" -> vm.nav.push(Screen.PinSetup("pin"))
                        "clear_pin" -> {
                            vm.clearAppPin()
                            vm.showToast(getString(R.string.pin_cleared))
                        }
                        "clear_destroy_pin" -> {
                            vm.clearDestroyPin()
                            vm.showToast(getString(R.string.destroy_pin_cleared))
                        }
                        "set_destroy_pin", "change_destroy_pin" ->
                            vm.nav.push(Screen.PinSetup("destroy_pin"))
                    }
                } else {
                    // self-destruct PIN works here too
                    vm.checkSelfDestructPin(pin)
                    error = getString(R.string.pin_wrong)
                }
            },
            onCancel = { vm.nav.pop() }
        )
    }

    @Composable
    private fun MainNavHost(
        accountsListState: LazyListState,
        accountTagRowState: ScrollState,
        settingsScrollState: ScrollState,
        screenStateHolder: androidx.compose.runtime.saveable.SaveableStateHolder
    ) {
        val context = LocalContext.current
        val direction = vm.nav.direction
        // slideInHorizontally/slideOutHorizontally take physical offsets;
        // the Modifier.offset used for the back gesture is already relative.
        val forwardSign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1
        val current = vm.nav.current
        val rootRestricted by vm.rootRestricted.collectAsState()
        val settings by vm.settings.collectAsState()

        // Defense in depth: if the restriction becomes active while a blocked
        // screen is open (e.g. restored after a config change), leave it
        // instead of exposing the feature.
        LaunchedEffect(current, rootRestricted) {
            if (rootRestricted && current.isRootBlocked()) {
                vm.nav.popToRoot()
                vm.showToast(context.getString(R.string.root_feature_blocked))
            }
        }

        BackHandler(enabled = vm.nav.canGoBack) { vm.nav.pop() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            SwipeBackContainer(
                canGoBack = vm.nav.canGoBack,
                predictiveBack = settings.predictiveBackAnimation,
                // The gesture has already slid the screen away by the time this
                // runs, so the pop itself must not animate again.
                onBack = { vm.nav.popFromGesture() }
            ) { progress ->
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val widthPx = constraints.maxWidth.toFloat()

                    // The screen being returned to. Drawn only while a gesture is
                    // running: composing it at rest would also start that
                    // screen's side effects (the scanner's camera, for one).
                    val previousScreen = vm.nav.previous
                    val showingPreview by remember {
                        derivedStateOf { progress.value > 0.004f }
                    }
                    if (previousScreen != null && showingPreview) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .offset {
                                    // Comes in from a third of a screen toward start,
                                    // the same fraction the push animation slides.
                                    IntOffset(
                                        ((progress.value - 1f) * widthPx / 3f).roundToInt(),
                                        0
                                    )
                                }
                        ) {
                            // No SaveableStateProvider here on purpose: the key
                            // would be the same one the current layer uses for a
                            // frame after the pop, and this layer only lives for
                            // the duration of the gesture anyway.
                            ScreenContent(
                                screen = previousScreen,
                                accountsListState = accountsListState,
                                accountTagRowState = accountTagRowState,
                                settingsScrollState = settingsScrollState,
                                screenStateHolder = screenStateHolder
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .offset { IntOffset((progress.value * widthPx).roundToInt(), 0) }
                    ) {
                        AnimatedContent(
                            targetState = current,
                            transitionSpec = {
                                if (vm.nav.instantTransition) {
                                    // Swipe-back already moved both screens into
                                    // place; animating here would snap them back
                                    // to the start position first.
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else {
                                    val slideSign = if (direction > 0) forwardSign else -forwardSign
                                    (slideInHorizontally(tween(280)) { slideSign * (it / 3) } + fadeIn(tween(220))) togetherWith
                                        (slideOutHorizontally(tween(260)) { -slideSign * (it / 5) } + fadeOut(tween(200)))
                                }
                            },
                            label = "nav"
                        ) { screen ->
                            screenStateHolder.SaveableStateProvider(screen.toString()) {
                                ScreenContent(
                                    screen = screen,
                                    accountsListState = accountsListState,
                                    accountTagRowState = accountTagRowState,
                                    settingsScrollState = settingsScrollState,
                                    screenStateHolder = screenStateHolder
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Everything one screen needs to draw itself.
     *
     * Split out of the navigation host so a back gesture in progress can draw
     * the screen underneath as well as the one being dragged away — the
     * predictive preview needs both, and they must be the same composable.
     */
    @Composable
    private fun ScreenContent(
        screen: Screen,
        accountsListState: LazyListState,
        accountTagRowState: ScrollState,
        settingsScrollState: ScrollState,
        screenStateHolder: androidx.compose.runtime.saveable.SaveableStateHolder
    ) {
        val context = LocalContext.current
        when (screen) {
            is Screen.Accounts -> AccountsScreen(
                vm = vm,
                listState = accountsListState,
                tagRowState = accountTagRowState,
                onAddScan = { vm.nav.push(Screen.Scan) },
                onAddManual = { vm.nav.push(Screen.AccountForm(accountId = null, prefill = null)) },
                onAddPaste = {
                    val clipboard = getSystemService(ClipboardManager::class.java)
                    val clipText = clipboard?.primaryClip
                        ?.takeIf { it.itemCount > 0 }
                        ?.getItemAt(0)
                        ?.coerceToText(this@MainActivity)
                        ?.toString()
                        .orEmpty()
                    val parsed = try {
                        OtpUriParser.parse(clipText)
                    } catch (_: Exception) {
                        null
                    }
                    if (parsed != null) {
                        vm.nav.push(Screen.AccountForm(accountId = null, prefill = parsed))
                    } else {
                        if (clipText.contains("Steam", ignoreCase = true)) {
                            vm.showToast(context.getString(R.string.steam_manual_hint))
                        } else {
                            vm.showToast(context.getString(R.string.error_uri_invalid))
                        }
                    }
                },
                onOpenDetail = { account -> vm.nav.push(Screen.Detail(account.id)) },
                onOpenSettings = { vm.nav.push(Screen.Settings) }
            )

            is Screen.AccountForm -> AccountFormScreen(
                vm = vm,
                accountId = screen.accountId,
                prefillUri = screen.prefill,
                // Leaving the form on purpose drops its draft, so
                // returning to edit the same account shows the stored
                // values rather than the previous typing.
                onDone = {
                    screenStateHolder.removeState(screen.toString())
                    vm.nav.pop()
                },
                onBack = {
                    screenStateHolder.removeState(screen.toString())
                    vm.nav.pop()
                }
            )

            is Screen.Detail -> DetailScreen(
                vm = vm,
                accountId = screen.accountId,
                onEdit = { account -> vm.nav.push(Screen.AccountForm(account.id)) },
                onDeleted = { vm.nav.popToRoot() },
                onBack = { vm.nav.pop() },
                onShare = { account -> vm.nav.push(Screen.ShareQr(account.id)) },
                // null when no biometrics on device — the option
                // simply doesn't show in the verification dialog
                onRequireBiometric = if (canAuthenticateBiometric()) {
                    { onSuccess ->
                        launchBiometric(
                            onSuccess = onSuccess,
                            onCancelled = { vm.showToast(context.getString(R.string.lock_cancelled)) },
                            onError = { msg -> vm.showToast(msg) }
                        )
                    }
                } else null,
                onRequireCredential = { onSuccess ->
                    launchCredential(
                        onSuccess = onSuccess,
                        onCancelled = { vm.showToast(context.getString(R.string.lock_cancelled)) },
                        onError = { msg -> vm.showToast(msg) }
                    )
                }
            )

            is Screen.Scan -> ScanScreen(
                vm = vm,
                onSaved = { vm.nav.pop() },
                onBack = { vm.nav.pop() }
            )

            is Screen.Settings -> SettingsScreen(
                vm = vm,
                scrollState = settingsScrollState,
                onBack = { vm.nav.pop() },
                onExport = { vm.nav.push(Screen.Export) },
                onImport = { vm.nav.push(Screen.Import) },
                onWebDav = { vm.nav.push(Screen.WebDav) },
                onAutoBackup = { vm.nav.push(Screen.AutoBackup) },
                onSecurityLevel = { vm.nav.push(Screen.SecurityLevel) },
                onOpenPinSetup = { vm.nav.push(Screen.PinSetup("pin")) },
                onOpenPinVerify = { next -> vm.nav.push(Screen.PinVerify(next)) },
                onRequireBiometric = { onSuccess ->
                    // Toggling the gate requires identity verification.
                    if (canAuthenticateBiometric()) {
                        launchBiometric(
                            onSuccess = onSuccess,
                            onCancelled = { vm.showToast(context.getString(R.string.lock_cancelled)) },
                            onError = { msg -> vm.showToast(msg) }
                        )
                    } else {
                        // No biometrics enrolled — nothing to verify with
                        AppLog.d("gate toggle without biometrics on device")
                        onSuccess()
                    }
                },
                onRequireCredential = { onSuccess ->
                    launchCredential(
                        onSuccess = onSuccess,
                        onCancelled = { vm.showToast(context.getString(R.string.lock_cancelled)) },
                        onError = { msg -> vm.showToast(msg) }
                    )
                },
                // Strict pair: null when the device has nothing that can really
                // verify, so the Verification settings entry can refuse to open
                // instead of falling through.
                onRequireBiometricStrict = if (canAuthenticateBiometric()) {
                    { onSuccess ->
                        launchBiometric(
                            onSuccess = onSuccess,
                            onCancelled = { vm.showToast(context.getString(R.string.lock_cancelled)) },
                            onError = { msg -> vm.showToast(msg) }
                        )
                    }
                } else null,
                onRequireCredentialStrict = if (isDeviceSecure()) {
                    { onSuccess ->
                        launchCredential(
                            onSuccess = onSuccess,
                            onCancelled = { vm.showToast(context.getString(R.string.lock_cancelled)) },
                            onError = { msg -> vm.showToast(msg) }
                        )
                    }
                } else null,
                onIntegrity = { vm.nav.push(Screen.Integrity) }
            )

            is Screen.VerifySettings -> VerifySettingsScreen(
                vm = vm,
                hiddenFeatures = vm.settings.value.devHiddenFeatures,
                onBack = { vm.nav.pop() }
            )

            is Screen.Permissions -> PermissionsScreen(
                onBack = { vm.nav.pop() }
            )

            is Screen.Appearance -> AppearanceSettingsScreen(
                vm = vm,
                hiddenFeatures = vm.settings.value.devHiddenFeatures,
                onBack = { vm.nav.pop() }
            )

            is Screen.IconSettings -> IconSettingsScreen(
                vm = vm,
                onBack = { vm.nav.pop() }
            )

            is Screen.IconPicker -> IconPickerScreen(
                vm = vm,
                accountId = screen.accountId,
                issuer = screen.issuer,
                onBack = { vm.nav.pop() }
            )

            is Screen.IconCrop -> IconCropScreen(
                vm = vm,
                accountId = screen.accountId,
                uri = screen.uri,
                onBack = { vm.nav.pop() },
                // Saving closes both the crop step and the picker underneath,
                // returning to the account form with the new icon visible.
                onSaved = {
                    vm.nav.pop()
                    vm.nav.pop()
                }
            )

            is Screen.ThemeSettings -> ThemeSettingsScreen(
                vm = vm,
                hiddenFeatures = vm.settings.value.devHiddenFeatures,
                onBack = { vm.nav.pop() }
            )

            is Screen.TopBarBlurSettings -> TopBarBlurSettingsScreen(
                vm = vm,
                onBack = { vm.nav.pop() }
            )

            is Screen.FontFamilySettings -> FontFamilySettingsScreen(
                vm = vm,
                onBack = { vm.nav.pop() }
            )

            is Screen.FontNotes -> FontNotesScreen(onBack = { vm.nav.pop() })

            is Screen.FontSettings -> FontSizeSettingsScreen(
                vm = vm,
                onBack = { vm.nav.pop() }
            )

            is Screen.HapticSettings -> HapticSettingsScreen(
                vm = vm,
                onBack = { vm.nav.pop() }
            )

            is Screen.LanguageSettings -> LanguageSettingsScreen(
                onBack = { vm.nav.pop() },
                onLanguageChanged = { lang ->
                    LanguagePrefs.set(this@MainActivity, lang)
                    // None of the bundled fonts covers Chinese, so a Chinese UI
                    // renders the system family; the effect above reverts the
                    // stored choice after the recreation. Writing it here as
                    // well would only make the old screen flip typeface once.
                    val targetLanguage = lang?.let { Locale.forLanguageTag(it).language }
                        ?: LanguagePrefs.systemLocale().language
                    if (!LanguagePrefs.resolvesToChinese(this@MainActivity, lang) && targetLanguage != "ar") {
                        // The recreated Activity can show the font page's
                        // Literata previews soon; warm those faces off the main
                        // thread while the recreation is under way.
                        LiterataFonts.preload(this@MainActivity)
                    }
                    recreate()
                }
            )

            is Screen.UpdateSettings -> UpdateSettingsScreen(
                vm = vm,
                onBack = { vm.nav.pop() }
            )

            is Screen.TagSettings -> TagSettingsScreen(
                vm = vm,
                onBack = { vm.nav.pop() },
                onManageTags = { vm.nav.push(Screen.Tags) }
            )

            is Screen.Export -> ExportScreen(
                vm = vm,
                onDone = { vm.nav.pop() },
                onBack = { vm.nav.pop() }
            )

            is Screen.SecurityLevel -> SecurityLevelScreen(
                vm = vm,
                onBack = { vm.nav.pop() }
            )

            is Screen.ExportToOthers -> ExportToOthersRoute(screen)

            is Screen.MigrationFile -> MigrationFileScreen(vm = vm, onBack = { vm.nav.pop() })

            is Screen.Import -> ImportScreen(
                vm = vm,
                onDone = { vm.nav.pop() },
                onBack = { vm.nav.pop() }
            )

            is Screen.Integrity -> IntegrityScreen(
                vm = vm,
                onBack = { vm.nav.pop() }
            )

            is Screen.WebDav -> WebDavScreen(
                vm = vm,
                onBack = { vm.nav.pop() },
                onManagePassword = { vm.nav.push(Screen.WebDavPassword) }
            )

            is Screen.WebDavPassword -> WebDavPasswordScreen(
                vm = vm,
                onBack = { vm.nav.pop() }
            )

            is Screen.AutoBackup -> AutoBackupScreen(
                vm = vm,
                onBack = { vm.nav.pop() }
            )

            is Screen.LanTransfer -> LanTransferScreen(
                vm = vm,
                onBack = { vm.nav.pop() },
                // Blocking a peer device is a security decision: verify
                // identity first (same pattern as the settings toggles).
                onRequireBiometric = if (canAuthenticateBiometric()) {
                    { onSuccess ->
                        launchBiometric(
                            onSuccess = onSuccess,
                            onCancelled = {
                                vm.showToast(context.getString(R.string.lock_cancelled))
                            },
                            onError = { msg -> vm.showToast(msg) }
                        )
                    }
                } else null,
                onRequireCredential = { onSuccess ->
                    launchCredential(
                        onSuccess = onSuccess,
                        onCancelled = {
                            vm.showToast(context.getString(R.string.lock_cancelled))
                        },
                        onError = { msg -> vm.showToast(msg) }
                    )
                }
            )

            is Screen.PinSetup -> PinSetupScreen(
                title = if (screen.mode == "destroy_pin")
                    stringResource(R.string.destroy_pin_title)
                else stringResource(R.string.pin_setup_title),
                description = if (screen.mode == "destroy_pin")
                    stringResource(R.string.destroy_pin_desc)
                else stringResource(R.string.pin_setup_desc),
                onValidate = if (screen.mode == "destroy_pin") {
                    // the destruct PIN must differ from the app PIN —
                    // otherwise any normal unlock could trigger self-destruct
                    { pin -> !(vm.hasLocalPin() && vm.verifyLocalPin(pin)) }
                } else null,
                validateError = if (screen.mode == "destroy_pin")
                    stringResource(R.string.destroy_pin_same_as_pin)
                else null,
                onDone = { pin ->
                    if (screen.mode == "destroy_pin") {
                        vm.setSelfDestructPin(pin)
                    } else {
                        vm.setAppPin(pin)
                    }
                    vm.showToast(context.getString(R.string.pin_saved))
                    vm.nav.pop()
                },
                onCancel = { vm.nav.pop() }
            )

            is Screen.PinVerify -> CurrentPinVerifyRoute(screen.next)

            is Screen.ShareQr -> ShareQrScreen(
                vm = vm,
                accountId = screen.accountId,
                onBack = { vm.nav.pop() }
            )

            is Screen.About -> AboutScreen(
                vm = vm,
                onBack = { vm.nav.pop() },
                onRequireBiometric = if (canAuthenticateBiometric()) {
                    { onSuccess ->
                        launchBiometric(
                            onSuccess = onSuccess,
                            onCancelled = { vm.showToast(context.getString(R.string.lock_cancelled)) },
                            onError = { msg -> vm.showToast(msg) }
                        )
                    }
                } else null,
                onRequireCredential = { onSuccess ->
                    launchCredential(
                        onSuccess = onSuccess,
                        onCancelled = { vm.showToast(context.getString(R.string.lock_cancelled)) },
                        onError = { msg -> vm.showToast(msg) }
                    )
                }
            )

            is Screen.Developer -> DeveloperScreen(
                vm = vm,
                onBack = { vm.nav.pop() },
                onRequireBiometric = if (canAuthenticateBiometric()) {
                    { onSuccess ->
                        launchBiometric(
                            onSuccess = onSuccess,
                            onCancelled = { vm.showToast(context.getString(R.string.lock_cancelled)) },
                            onError = { msg -> vm.showToast(msg) }
                        )
                    }
                } else null,
                onRequireCredential = { onSuccess ->
                    launchCredential(
                        onSuccess = onSuccess,
                        onCancelled = { vm.showToast(context.getString(R.string.lock_cancelled)) },
                        onError = { msg -> vm.showToast(msg) }
                    )
                }
            )

            is Screen.Manual -> ManualScreen(
                onBack = { vm.nav.pop() }
            )

            is Screen.SortOrder -> SortOrderScreen(
                vm = vm,
                onBack = { vm.nav.pop() }
            )

            is Screen.GoogleImport -> GoogleImportScreen(
                vm = vm,
                onBack = { vm.nav.pop() },
                onImported = { vm.nav.pop() }
            )

            is Screen.FileImport -> FileImportScreen(
                vm = vm,
                onBack = { vm.nav.pop() },
                onImported = { vm.nav.pop() }
            )

            is Screen.ThirdPartyImport -> ThirdPartyImportScreen(
                vm = vm,
                onBack = { vm.nav.pop() }
            )

            is Screen.Attributions -> AttributionsScreen(
                vm = vm,
                onBack = { vm.nav.pop() }
            )

            is Screen.Donation -> DonationScreen(
                vm = vm,
                onBack = { vm.nav.pop() }
            )

            is Screen.Tags -> TagsScreen(
                vm = vm,
                onBack = { vm.nav.pop() },
                onManageAccounts = { tag -> vm.nav.push(Screen.TagAccounts(tag.id)) }
            )

            is Screen.TagAccounts -> TagAccountsScreen(
                vm = vm,
                tagId = screen.tagId,
                onBack = { vm.nav.pop() }
            )
        }
    }
}
