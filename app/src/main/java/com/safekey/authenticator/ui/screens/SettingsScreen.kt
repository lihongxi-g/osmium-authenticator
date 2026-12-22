package com.safekey.authenticator.ui.screens

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.safekey.authenticator.BuildConfig
import com.safekey.authenticator.MainViewModel
import com.safekey.authenticator.R
import com.safekey.authenticator.data.AppSettings
import com.safekey.authenticator.security.AppLog
import com.safekey.authenticator.security.ClipboardHelper
import com.safekey.authenticator.ui.components.AppIcons
import com.safekey.authenticator.ui.components.IosAlertDialog
import com.safekey.authenticator.ui.components.IosDialogAction
import com.safekey.authenticator.ui.components.IosDisclosureChevron
import com.safekey.authenticator.ui.components.IosGroupedList
import com.safekey.authenticator.ui.components.IosHairline
import com.safekey.authenticator.ui.components.IosSwitch
import com.safekey.authenticator.ui.components.IosTextField
import com.safekey.authenticator.ui.components.SectionHeader
import com.safekey.authenticator.ui.components.SettingRow
import com.safekey.authenticator.ui.components.SimpleTopBar
import com.safekey.authenticator.ui.components.integrityLevelLabel
import com.safekey.authenticator.ui.components.scrollBelowTopBar
import com.safekey.authenticator.ui.dev.DevStrings
import com.safekey.authenticator.ui.navigation.Screen
import com.safekey.authenticator.ui.theme.iosPalette

/**
 * Developer-mode ids that live on the appearance page. The main list shows the
 * single entry row as long as at least one of them is still visible.
 */
private val APPEARANCE_FEATURES =
    listOf("theme", "fontFamily", "fontSize", "haptic", "predictiveBack", "sort", "tags", "language")

@Composable
fun SettingsScreen(
    vm: MainViewModel,
    scrollState: ScrollState,
    onBack: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onWebDav: () -> Unit,
    onAutoBackup: () -> Unit,
    onIntegrity: () -> Unit,
    onOpenPinSetup: () -> Unit,
    onOpenPinVerify: (String) -> Unit,
    onRequireBiometric: ((onSuccess: () -> Unit) -> Unit)? = null,
    onRequireCredential: ((onSuccess: () -> Unit) -> Unit)? = null,
    onRequireBiometricStrict: ((onSuccess: () -> Unit) -> Unit)? = null,
    onRequireCredentialStrict: ((onSuccess: () -> Unit) -> Unit)? = null,
    onSecurityLevel: () -> Unit = {}
) {
    val settings by vm.settings.collectAsState()
    val accounts by vm.accounts.collectAsState()
    val context = LocalContext.current
    val palette = iosPalette
    val hasPin = vm.hasLocalPin()
    val hasDestroyPin = vm.pinManager.hasDestroyPin()
    val rootRestricted by vm.rootRestricted.collectAsState()
    val rootReport by vm.rootReport.collectAsState()
    val dev = DevStrings.forContext(context)
    val hiddenFeatures = settings.devHiddenFeatures

    var showDestroyModeDialog by remember { mutableStateOf(false) }
    var showThresholdDialog by remember { mutableStateOf(false) }
    var showOffsetDialog by remember { mutableStateOf(false) }
    var offsetInput by remember { mutableStateOf("") }
    var pendingToggle by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var pendingNav by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showVerifyDialog by remember { mutableStateOf(false) }
    var verifyStrict by remember { mutableStateOf(false) }
    var showNoMethodDialog by remember { mutableStateOf(false) }
    var pinMode by remember { mutableStateOf(false) }
    var pinError by remember { mutableStateOf<String?>(null) }
    var rootDialogTarget by remember { mutableStateOf<String?>(null) }

    fun executeToggle(p: Pair<String, Boolean>) {
        when (p.first) {
            "gate" -> vm.setGateOnOpen(p.second)
            "screenshot" -> vm.setAllowScreenshots(p.second)
            "hideCodes" -> vm.setHideCodes(p.second)
        }
    }

    fun verifyRequired(id: String): Boolean =
        id in AppSettings.VERIFY_ALWAYS_ON || id !in settings.verifyOptOut

    fun askVerify(strict: Boolean = false, action: () -> Unit) {
        pendingNav = action
        verifyStrict = strict
        showVerifyDialog = true
    }

    fun askVerifyToggle(kind: String, target: Boolean) {
        pendingToggle = kind to target
        verifyStrict = false
        showVerifyDialog = true
    }

    fun executePending() {
        val nav = pendingNav
        val toggle = pendingToggle
        pendingNav = null
        pendingToggle = null
        verifyStrict = false
        if (nav != null) nav() else if (toggle != null) executeToggle(toggle)
    }

    fun rootBlocked(kind: String): Boolean {
        if (!rootRestricted) return false
        rootDialogTarget = kind
        return true
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = palette.groupedBackground,
            topBar = { SimpleTopBar(title = stringResource(R.string.settings_title), onBack = onBack) }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .scrollBelowTopBar(padding, scrollState)
            ) {
                // ------------------------------------------------ appearance
                if (APPEARANCE_FEATURES.any { it !in hiddenFeatures }) {
                    SectionHeader(stringResource(R.string.settings_appearance), topSpacing = 4.dp)
                    IosGroupedList(
                        rows = listOf {
                            SettingRow(
                                icon = AppIcons.Palette,
                                badgeColor = palette.indigo,
                                title = stringResource(R.string.settings_appearance),
                                description = stringResource(R.string.appearance_desc),
                                grouped = true,
                                showChevron = true,
                                trailing = {
                                    Text(
                                        text = when (settings.themeMode) {
                                            AppSettings.THEME_LIGHT -> stringResource(R.string.theme_light)
                                            AppSettings.THEME_DARK -> stringResource(R.string.theme_dark)
                                            else -> stringResource(R.string.theme_system)
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.secondaryLabel
                                    )
                                },
                                onClick = { vm.nav.push(Screen.Appearance) }
                            )
                        }
                    )
                }

                // -------------------------------------------------- security
                SectionHeader(stringResource(R.string.settings_security))

                if (rootRestricted) {
                    Text(
                        text = stringResource(R.string.root_section_locked),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.destructive,
                        modifier = Modifier.padding(horizontal = 32.dp, vertical = 4.dp)
                    )
                }

                IosGroupedList(
                    rows = buildList {
                        if ("gate" !in hiddenFeatures) add {
                            SettingRow(
                                icon = AppIcons.Fingerprint,
                                badgeColor = palette.accent,
                                title = stringResource(R.string.gate_on_open),
                                description = stringResource(R.string.gate_on_open_desc),
                                grouped = true,
                                trailing = {
                                    IosSwitch(
                                        checked = settings.gateOnOpen,
                                        onCheckedChange = { target ->
                                            if (!rootBlocked("setting")) {
                                                askVerifyToggle("gate", target)
                                            }
                                        }
                                    )
                                }
                            )
                        }

                        if ("screenshots" !in hiddenFeatures) add {
                            SettingRow(
                                icon = AppIcons.Visibility,
                                badgeColor = palette.teal,
                                title = stringResource(R.string.allow_screenshots),
                                description = stringResource(R.string.allow_screenshots_desc),
                                grouped = true,
                                trailing = {
                                    IosSwitch(
                                        checked = settings.allowScreenshots,
                                        onCheckedChange = { target ->
                                            if (!rootBlocked("setting")) {
                                                askVerifyToggle("screenshot", target)
                                            }
                                        }
                                    )
                                }
                            )
                        }

                        if ("hideCodes" !in hiddenFeatures) add {
                            SettingRow(
                                icon = AppIcons.VisibilityOff,
                                badgeColor = palette.indigo,
                                title = stringResource(R.string.hide_codes),
                                description = stringResource(R.string.hide_codes_desc),
                                grouped = true,
                                trailing = {
                                    IosSwitch(
                                        checked = settings.hideCodes,
                                        onCheckedChange = { target ->
                                            if (!rootBlocked("setting")) {
                                                askVerifyToggle("hideCodes", target)
                                            }
                                        }
                                    )
                                }
                            )
                        }

                        if ("timeOffset" !in hiddenFeatures) add {
                            SettingRow(
                                icon = AppIcons.Timer,
                                badgeColor = palette.orange,
                                title = stringResource(R.string.time_offset),
                                description = stringResource(
                                    R.string.time_offset_desc,
                                    settings.timeOffsetSeconds
                                ),
                                grouped = true,
                                showChevron = true,
                                onClick = {
                                    offsetInput = settings.timeOffsetSeconds.toString()
                                    showOffsetDialog = true
                                }
                            )
                        }

                        if ("integrity" !in hiddenFeatures) add {
                            SettingRow(
                                icon = AppIcons.Security,
                                badgeColor = palette.green,
                                title = stringResource(R.string.integrity_entry_title),
                                description = stringResource(R.string.integrity_entry_desc),
                                grouped = true,
                                showChevron = true,
                                trailing = {
                                    Text(
                                        text = rootReport?.let { integrityLevelLabel(it.level) }
                                            ?: stringResource(R.string.loading),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.secondaryLabel
                                    )
                                },
                                onClick = onIntegrity
                            )
                        }

                        if ("verifySettings" !in hiddenFeatures) add {
                            SettingRow(
                                icon = AppIcons.Fingerprint,
                                badgeColor = palette.accent,
                                title = stringResource(R.string.verify_settings_title),
                                description = stringResource(R.string.verify_settings_desc),
                                grouped = true,
                                showChevron = true,
                                onClick = {
                                    if (!rootBlocked("feature")) {
                                        if (onRequireBiometricStrict == null &&
                                            onRequireCredentialStrict == null &&
                                            !hasPin
                                        ) {
                                            showNoMethodDialog = true
                                        } else {
                                            askVerify(strict = true) { vm.nav.push(Screen.VerifySettings) }
                                        }
                                    }
                                }
                            )
                        }

                        add {
                            SettingRow(
                                icon = AppIcons.Security,
                                badgeColor = palette.purple,
                                title = stringResource(R.string.security_level_title),
                                description = stringResource(R.string.security_level_desc),
                                grouped = true,
                                showChevron = true,
                                onClick = onSecurityLevel
                            )
                        }
                    }
                )

                // ------------------------------------------------------- PIN
                if ("pin" !in hiddenFeatures) {
                    SectionHeader(stringResource(R.string.settings_pin))
                    IosGroupedList(
                        rows = listOf {
                            SettingRow(
                                icon = AppIcons.Keyboard,
                                badgeColor = palette.gray,
                                title = if (hasPin) stringResource(R.string.app_pin_manage)
                                else stringResource(R.string.app_pin_setup),
                                description = stringResource(R.string.app_pin_desc),
                                grouped = true,
                                showChevron = true,
                                onClick = {
                                    if (hasPin) onOpenPinVerify("change_pin") else onOpenPinSetup()
                                }
                            )
                        }
                    )
                    if (hasPin) {
                        Text(
                            text = stringResource(R.string.pin_clear_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.destructive,
                            modifier = Modifier
                                .clickable { onOpenPinVerify("clear_pin") }
                                .padding(horizontal = 32.dp, vertical = 8.dp)
                        )
                    }
                }

                // --------------------------------------------- self-destruct
                if ("destroy" !in hiddenFeatures) {
                    SectionHeader(stringResource(R.string.settings_destroy))
                    IosGroupedList(
                        rows = buildList {
                            add {
                                SettingRow(
                                    icon = AppIcons.Warning,
                                    badgeColor = palette.destructive,
                                    title = stringResource(R.string.destroy_mode),
                                    description = stringResource(R.string.destroy_mode_desc),
                                    grouped = true,
                                    showChevron = true,
                                    trailing = {
                                        Text(
                                            text = when (settings.destroyMode) {
                                                AppSettings.DESTROY_PIN -> stringResource(R.string.destroy_mode_pin)
                                                AppSettings.DESTROY_FAIL_COUNT -> stringResource(R.string.destroy_mode_failures)
                                                else -> stringResource(R.string.clipboard_off)
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.secondaryLabel
                                        )
                                    },
                                    onClick = { if (!rootBlocked("feature")) showDestroyModeDialog = true }
                                )
                            }
                            if (settings.destroyMode == AppSettings.DESTROY_PIN) add {
                                SettingRow(
                                    icon = AppIcons.VpnKey,
                                    badgeColor = palette.orange,
                                    title = if (hasDestroyPin) stringResource(R.string.destroy_pin_manage)
                                    else stringResource(R.string.destroy_pin_setup),
                                    description = stringResource(R.string.destroy_pin_desc),
                                    grouped = true,
                                    showChevron = true,
                                    onClick = {
                                        if (!rootBlocked("feature")) {
                                            if (hasPin) {
                                                onOpenPinVerify(
                                                    if (hasDestroyPin) "change_destroy_pin"
                                                    else "set_destroy_pin"
                                                )
                                            } else {
                                                vm.nav.push(Screen.PinSetup("destroy_pin"))
                                            }
                                        }
                                    }
                                )
                            }
                            if (settings.destroyMode == AppSettings.DESTROY_FAIL_COUNT) add {
                                SettingRow(
                                    icon = AppIcons.Refresh,
                                    badgeColor = palette.orange,
                                    title = stringResource(R.string.fail_threshold),
                                    description = stringResource(R.string.fail_threshold_desc),
                                    grouped = true,
                                    showChevron = true,
                                    trailing = {
                                        Text(
                                            text = settings.failThreshold.toString(),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.secondaryLabel
                                        )
                                    },
                                    onClick = { if (!rootBlocked("feature")) showThresholdDialog = true }
                                )
                            }
                        }
                    )
                    if (settings.destroyMode == AppSettings.DESTROY_PIN && hasDestroyPin) {
                        Text(
                            text = stringResource(R.string.destroy_pin_clear_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.destructive,
                            modifier = Modifier
                                .clickable { if (!rootBlocked("feature")) onOpenPinVerify("clear_destroy_pin") }
                                .padding(horizontal = 32.dp, vertical = 8.dp)
                        )
                    }
                }

                // ------------------------------------------------------ data
                SectionHeader(stringResource(R.string.settings_data))
                IosGroupedList(
                    rows = buildList {
                        if ("thirdparty" !in hiddenFeatures) add {
                            SettingRow(
                                icon = AppIcons.ImportExport,
                                badgeColor = palette.teal,
                                title = stringResource(R.string.thirdparty_import_title),
                                description = stringResource(R.string.thirdparty_import_desc),
                                grouped = true,
                                showChevron = true,
                                onClick = { if (!rootBlocked("feature")) vm.nav.push(Screen.ThirdPartyImport) }
                            )
                        }
                        if ("export" !in hiddenFeatures) add {
                            SettingRow(
                                icon = AppIcons.FileUpload,
                                badgeColor = palette.accent,
                                title = stringResource(R.string.export_vault),
                                description = stringResource(R.string.export_vault_desc),
                                grouped = true,
                                showChevron = true,
                                onClick = {
                                    if (!rootBlocked("feature")) {
                                        if (verifyRequired(AppSettings.VERIFY_EXPORT)) {
                                            askVerify { onExport() }
                                        } else {
                                            onExport()
                                        }
                                    }
                                }
                            )
                        }
                        if ("export" !in hiddenFeatures) add {
                            SettingRow(
                                icon = AppIcons.ImportExport,
                                badgeColor = palette.indigo,
                                title = stringResource(R.string.export_other_title),
                                description = stringResource(R.string.export_other_desc),
                                grouped = true,
                                showChevron = true,
                                onClick = {
                                    if (!rootBlocked("feature")) {
                                        if (verifyRequired(AppSettings.VERIFY_EXPORT_OTHER)) {
                                            val canVerify = hasPin || onRequireBiometricStrict != null || onRequireCredentialStrict != null
                                            askVerify(strict = canVerify) {
                                                vm.nav.push(Screen.ExportToOthers(identityVerified = canVerify))
                                            }
                                        } else {
                                            vm.nav.push(Screen.ExportToOthers())
                                        }
                                    }
                                }
                            )
                        }
                        if ("import" !in hiddenFeatures) add {
                            SettingRow(
                                icon = AppIcons.FileDownload,
                                badgeColor = palette.green,
                                title = stringResource(R.string.import_vault),
                                description = stringResource(R.string.import_vault_desc),
                                grouped = true,
                                showChevron = true,
                                onClick = {
                                    if (!rootBlocked("feature")) {
                                        if (verifyRequired(AppSettings.VERIFY_IMPORT)) {
                                            askVerify { onImport() }
                                        } else {
                                            onImport()
                                        }
                                    }
                                }
                            )
                        }
                        if ("lan" !in hiddenFeatures) add {
                            SettingRow(
                                icon = AppIcons.Wifi,
                                badgeColor = palette.accent,
                                title = stringResource(R.string.lan_transfer_title),
                                description = stringResource(R.string.lan_transfer_desc),
                                grouped = true,
                                showChevron = true,
                                onClick = {
                                    if (!rootBlocked("feature")) {
                                        if (verifyRequired(AppSettings.VERIFY_LAN)) {
                                            askVerify { vm.nav.push(Screen.LanTransfer) }
                                        } else {
                                            vm.nav.push(Screen.LanTransfer)
                                        }
                                    }
                                }
                            )
                        }
                        if ("webdav" !in hiddenFeatures) add {
                            SettingRow(
                                icon = AppIcons.Dns,
                                badgeColor = palette.purple,
                                title = stringResource(R.string.webdav_title),
                                description = stringResource(R.string.webdav_desc),
                                grouped = true,
                                showChevron = true,
                                onClick = {
                                    if (!rootBlocked("feature")) {
                                        if (verifyRequired(AppSettings.VERIFY_WEBDAV)) {
                                            askVerify { onWebDav() }
                                        } else {
                                            onWebDav()
                                        }
                                    }
                                }
                            )
                        }
                        if ("autobackup" !in hiddenFeatures) add {
                            SettingRow(
                                icon = AppIcons.Timer,
                                badgeColor = palette.orange,
                                title = stringResource(R.string.auto_backup_title),
                                description = stringResource(R.string.auto_backup_desc),
                                grouped = true,
                                showChevron = true,
                                onClick = {
                                    if (!rootBlocked("feature")) {
                                        if (verifyRequired(AppSettings.VERIFY_AUTO_BACKUP)) {
                                            askVerify { onAutoBackup() }
                                        } else {
                                            onAutoBackup()
                                        }
                                    }
                                }
                            )
                        }
                        add {
                            SettingRow(
                                icon = AppIcons.SwapVert,
                                badgeColor = palette.gray,
                                title = stringResource(R.string.accounts_count, accounts.size),
                                grouped = true
                            )
                        }
                    }
                )

                // ----------------------------------------------- permissions
                SectionHeader(stringResource(R.string.permissions_title))
                IosGroupedList(
                    rows = listOf {
                        SettingRow(
                            icon = AppIcons.Security,
                            badgeColor = palette.orange,
                            title = stringResource(R.string.permissions_manage_title),
                            description = stringResource(R.string.permissions_desc),
                            grouped = true,
                            showChevron = true,
                            onClick = { vm.nav.push(Screen.Permissions) }
                        )
                    }
                )

                // ----------------------------------------------------- about
                SectionHeader(stringResource(R.string.settings_about))
                IosGroupedList(
                    rows = buildList {
                        if ("log" !in hiddenFeatures) add {
                            SettingRow(
                                icon = AppIcons.BugReport,
                                badgeColor = palette.gray,
                                title = stringResource(R.string.export_log),
                                description = stringResource(R.string.export_log_desc),
                                grouped = true,
                                onClick = {
                                    val text = AppLog.exportText()
                                    ClipboardHelper.copy(context, text)
                                    AppLog.d("log exported to clipboard (${text.length} chars)")
                                    vm.showToast(context.getString(R.string.export_log_done))
                                }
                            )
                        }
                        if ("manual" !in hiddenFeatures) add {
                            SettingRow(
                                icon = AppIcons.MenuBook,
                                badgeColor = palette.teal,
                                title = stringResource(R.string.manual_title),
                                description = stringResource(R.string.manual_entry_desc),
                                grouped = true,
                                showChevron = true,
                                onClick = { vm.nav.push(Screen.Manual) }
                            )
                        }
                        add {
                            SettingRow(
                                icon = AppIcons.Info,
                                badgeColor = palette.accent,
                                title = stringResource(R.string.settings_about),
                                description = stringResource(R.string.about_entry_desc),
                                grouped = true,
                                showChevron = true,
                                trailing = {
                                    Text(
                                        text = BuildConfig.VERSION_NAME,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.secondaryLabel
                                    )
                                },
                                onClick = { vm.nav.push(Screen.About) }
                            )
                        }
                        if ("updates" !in hiddenFeatures) add {
                            SettingRow(
                                icon = AppIcons.Refresh,
                                badgeColor = palette.green,
                                title = stringResource(R.string.update_settings_title),
                                description = stringResource(R.string.update_settings_desc),
                                grouped = true,
                                showChevron = true,
                                onClick = { vm.nav.push(Screen.UpdateSettings) }
                            )
                        }
                    }
                )

                // -------------------------------------------- developer mode
                if (settings.devModeEnabled) {
                    SectionHeader(dev.sectionTitle)
                    IosGroupedList(
                        rows = listOf {
                            SettingRow(
                                icon = AppIcons.Security,
                                badgeColor = palette.gray,
                                title = dev.sectionTitle,
                                description = dev.entryDesc,
                                grouped = true,
                                showChevron = true,
                                onClick = { askVerify { vm.nav.push(Screen.Developer) } }
                            )
                        }
                    )
                }

                Spacer(Modifier.height(28.dp))
            }
        }

        // ---- PIN entry overlay for sensitive toggles ----
        if (pinMode) {
            val attempts = vm.remainingAttempts()
            PinVerifyScreen(
                title = stringResource(R.string.pin_verify_title),
                subtitle = stringResource(R.string.pin_verify_subtitle),
                error = pinError,
                remainingAttempts = attempts,
                onVerify = { pin ->
                    if (vm.onPinEntered(pin)) {
                        pinMode = false
                        pinError = null
                        executePending()
                    } else {
                        pinError = context.getString(R.string.pin_wrong)
                        vm.checkSelfDestructPin(pin)
                    }
                },
                onCancel = {
                    pinMode = false
                    pinError = null
                    pendingToggle = null
                    pendingNav = null
                    verifyStrict = false
                }
            )
        }

        // ---- verification method chooser ----
        if (showVerifyDialog && (pendingToggle != null || pendingNav != null) && !pinMode) {
            val bio = if (verifyStrict) onRequireBiometricStrict else onRequireBiometric
            val cred = if (verifyStrict) onRequireCredentialStrict else onRequireCredential
            IosAlertDialog(
                title = stringResource(R.string.verify_title),
                actions = listOf(
                    IosDialogAction(
                        label = stringResource(R.string.cancel),
                        bold = true,
                        onClick = {
                            showVerifyDialog = false
                            pendingToggle = null
                            pendingNav = null
                            verifyStrict = false
                        }
                    )
                )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    var count = 0
                    if (bio != null) {
                        VerifyOptionRow(AppIcons.Fingerprint, stringResource(R.string.verify_biometric)) {
                            showVerifyDialog = false
                            bio { executePending() }
                        }
                        count++
                    }
                    if (cred != null) {
                        if (count > 0) IosHairline()
                        VerifyOptionRow(AppIcons.Security, stringResource(R.string.verify_credential)) {
                            showVerifyDialog = false
                            cred { executePending() }
                        }
                        count++
                    }
                    if (hasPin) {
                        if (count > 0) IosHairline()
                        VerifyOptionRow(AppIcons.Keyboard, stringResource(R.string.verify_pin)) {
                            showVerifyDialog = false
                            pinMode = true
                            pinError = null
                        }
                    }
                }
            }
        }

        if (showNoMethodDialog) {
            IosAlertDialog(
                title = stringResource(R.string.verify_no_method_title),
                actions = listOf(
                    IosDialogAction(
                        label = stringResource(R.string.close),
                        bold = true,
                        onClick = { showNoMethodDialog = false }
                    )
                )
            ) {
                Text(
                    text = stringResource(R.string.verify_no_method_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.secondaryLabel,
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    // ------------------------------------------------------------ dialogs

    if (showDestroyModeDialog) {
        IosAlertDialog(
            title = stringResource(R.string.destroy_mode),
            actions = listOf(
                IosDialogAction(
                    label = stringResource(R.string.close),
                    bold = true,
                    onClick = { showDestroyModeDialog = false }
                )
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = stringResource(R.string.destroy_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.destructive,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                ThemeOption(stringResource(R.string.clipboard_off), AppSettings.DESTROY_OFF, settings.destroyMode) {
                    vm.setDestroyMode(it)
                    showDestroyModeDialog = false
                }
                IosHairline()
                ThemeOption(stringResource(R.string.destroy_mode_pin), AppSettings.DESTROY_PIN, settings.destroyMode) {
                    vm.setDestroyMode(it)
                    showDestroyModeDialog = false
                }
                IosHairline()
                ThemeOption(stringResource(R.string.destroy_mode_failures), AppSettings.DESTROY_FAIL_COUNT, settings.destroyMode) {
                    vm.setDestroyMode(it)
                    showDestroyModeDialog = false
                }
            }
        }
    }

    if (showOffsetDialog) {
        IosAlertDialog(
            title = stringResource(R.string.time_offset),
            actions = listOf(
                IosDialogAction(
                    label = stringResource(R.string.cancel),
                    onClick = { showOffsetDialog = false }
                ),
                IosDialogAction(
                    label = stringResource(R.string.save),
                    bold = true,
                    onClick = {
                        val v = offsetInput.toIntOrNull()
                        if (v != null && v in -600..600) {
                            vm.setTimeOffsetSeconds(v)
                            showOffsetDialog = false
                        }
                    }
                )
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = stringResource(R.string.time_offset_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryLabel,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                IosTextField(
                    value = offsetInput,
                    onValueChange = { offsetInput = it },
                    placeholder = "0",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            }
        }
    }

    if (showThresholdDialog) {
        IosAlertDialog(
            title = stringResource(R.string.fail_threshold),
            actions = listOf(
                IosDialogAction(
                    label = stringResource(R.string.close),
                    bold = true,
                    onClick = { showThresholdDialog = false }
                )
            )
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                listOf(3, 5, 10).forEachIndexed { idx, t ->
                    ThemeOption(t.toString(), t, settings.failThreshold) {
                        vm.setFailThreshold(it)
                        showThresholdDialog = false
                    }
                    if (idx < 2) IosHairline()
                }
            }
        }
    }

    val dialogKind = rootDialogTarget
    if (dialogKind != null) {
        IosAlertDialog(
            title = null,
            actions = listOf(
                IosDialogAction(
                    label = stringResource(R.string.close),
                    bold = true,
                    onClick = { rootDialogTarget = null }
                )
            )
        ) {
            Text(
                text = stringResource(
                    if (dialogKind == "setting") R.string.root_setting_locked
                    else R.string.root_feature_blocked
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.label,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun VerifyOptionRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    val palette = iosPalette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = palette.accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = palette.label,
            modifier = Modifier.weight(1f)
        )
        IosDisclosureChevron()
    }
}

@Composable
private fun <T> ThemeOption(label: String, value: T, selected: T, onSelect: (T) -> Unit) {
    val palette = iosPalette
    val isSelected = selected == value
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect(value) }
            .padding(vertical = 11.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (isSelected) palette.accent else palette.label,
            modifier = Modifier.weight(1f)
        )
        if (isSelected) {
            Icon(
                imageVector = AppIcons.Checkmark,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = palette.accent
            )
        }
    }
}
