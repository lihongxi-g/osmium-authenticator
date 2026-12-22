package com.safekey.authenticator.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.safekey.authenticator.MainViewModel
import com.safekey.authenticator.R
import com.safekey.authenticator.data.AppSettings
import com.safekey.authenticator.security.KeystoreTools
import com.safekey.authenticator.security.RootState
import com.safekey.authenticator.ui.components.AppIcons
import com.safekey.authenticator.ui.components.IosAlertDialog
import com.safekey.authenticator.ui.components.IosDialogAction
import com.safekey.authenticator.ui.components.IosGroupedCard
import com.safekey.authenticator.ui.components.IosGroupedList
import com.safekey.authenticator.ui.components.IosHairline
import com.safekey.authenticator.ui.components.IosTextField
import com.safekey.authenticator.ui.components.SectionHeader
import com.safekey.authenticator.ui.components.SettingRow
import com.safekey.authenticator.ui.components.SimpleTopBar
import com.safekey.authenticator.ui.components.UpdateAvailableDialog
import com.safekey.authenticator.ui.components.integrityCheckTitle
import com.safekey.authenticator.ui.components.integrityStatusColor
import com.safekey.authenticator.ui.components.scrollBelowTopBar
import com.safekey.authenticator.ui.dev.DevStrings
import com.safekey.authenticator.ui.theme.iosPalette
import com.safekey.authenticator.update.UpdateChecker
import com.safekey.authenticator.update.UpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Developer-mode panel — English / Simplified Chinese only (see [DevStrings]).
 *
 * Entering requires identity verification from Settings (every time), and
 * every risky action runs the full ceremony: identity verification → risk
 * disclaimer → typed confirmation phrase.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeveloperScreen(
    vm: MainViewModel,
    onBack: () -> Unit,
    onRequireBiometric: ((onSuccess: () -> Unit) -> Unit)? = null,
    onRequireCredential: ((onSuccess: () -> Unit) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by vm.settings.collectAsState()
    val rootReport by vm.rootReport.collectAsState()
    val dev = DevStrings.forContext(context)

    var scanning by remember { mutableStateOf(false) }
    var showReport by remember { mutableStateOf(false) }
    var showKeystore by remember { mutableStateOf(false) }
    var keystoreStatus by remember { mutableStateOf<KeystoreTools.KeystoreStatus?>(null) }
    var keystoreLoading by remember { mutableStateOf(false) }
    var showHideList by remember { mutableStateOf(false) }
    var reencrypting by remember { mutableStateOf(false) }
    // Preview of the update dialog: newest GitHub release, whatever this build is.
    var updatePreview by remember { mutableStateOf<UpdateInfo?>(null) }
    var updatePreviewLoading by remember { mutableStateOf(false) }

    // Ceremony state machine: null = closed, otherwise the target action.
    var ceremony by remember { mutableStateOf<String?>(null) }
    var ceremonyStage by remember { mutableStateOf(0) } // 0 auth, 1 disclaimer, 2 phrase
    var disclaimerAccepted by remember { mutableStateOf(false) }
    var phraseInput by remember { mutableStateOf("") }
    var phraseError by remember { mutableStateOf(false) }
    var showPinEntry by remember { mutableStateOf(false) }
    var pinError by remember { mutableStateOf<String?>(null) }

    fun ceremonyPhrase(): String = when (ceremony) {
        "disable" -> dev.phraseDisableRootSecurity
        "plaintext" -> dev.phrasePlaintextExport
        "reencrypt" -> dev.phraseReencrypt
        else -> ""
    }

    fun resetCeremony() {
        ceremony = null
        ceremonyStage = 0
        disclaimerAccepted = false
        phraseInput = ""
        phraseError = false
    }

    fun runReencrypt() {
        reencrypting = true
        scope.launch {
            val result = KeystoreTools.reencryptAll(context)
            reencrypting = false
            vm.showToast(
                if (result.ok) {
                    dev.reencryptDonePrefix + result.fields
                } else {
                    dev.reencryptFailed + (result.error?.let { " ($it)" } ?: "")
                }
            )
        }
    }

    fun finishCeremony() {
        when (ceremony) {
            "disable" -> vm.setDevDisableRootSecurity(true)
            "plaintext" -> vm.setDevPlaintextExport(true)
            "reencrypt" -> runReencrypt()
            "exit" -> {
                vm.disableDeveloperMode()
                vm.showToast(dev.devDisabled)
                resetCeremony()
                onBack()
                return
            }
        }
        resetCeremony()
    }

    fun afterAuth() {
        if (ceremony == "exit") finishCeremony() else ceremonyStage = 1
    }

    fun openCeremony(target: String) {
        ceremony = target
        ceremonyStage = 0
        disclaimerAccepted = false
        phraseInput = ""
        phraseError = false
    }

    Scaffold(
        topBar = { SimpleTopBar(title = dev.sectionTitle, onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scrollBelowTopBar(padding)
                .padding(bottom = 24.dp)
        ) {
            val report = rootReport
            val palette = iosPalette

            SectionHeader(dev.rootStatusLabel, topSpacing = 8.dp)
            IosGroupedCard {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                        text = when {
                            report == null -> dev.rootStatusUnknown
                            report.compromised -> dev.rootStatusDetected
                            else -> dev.rootStatusClean
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (report?.compromised == true) {
                            palette.destructive
                        } else {
                            palette.label
                        }
                    )
                    if (report != null) {
                        Text(
                            text = dev.lastChecked.replace(
                                "%s",
                                SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
                                    .format(Date(report.checkedAt))
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.secondaryLabel,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    if (report?.compromised == true) {
                        Text(
                            text = if (settings.devDisableRootSecurity) {
                                dev.restrictionLifted
                            } else {
                                dev.restrictionActive
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (settings.devDisableRootSecurity) {
                                palette.accent
                            } else {
                                palette.destructive
                            },
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            IosGroupedList(
                rows = listOf(
                    {
                        SettingRow(
                            icon = AppIcons.Search,
                            badgeColor = palette.accent,
                            title = dev.runRootCheck,
                            description = if (scanning) dev.scanning else dev.runRootCheckDesc,
                            showChevron = true,
                            grouped = true,
                            onClick = {
                                if (!scanning) {
                                    scanning = true
                                    scope.launch {
                                        RootState.refresh(context, force = true)
                                        scanning = false
                                        showReport = true
                                    }
                                }
                            }
                        )
                    },
                    {
                        SettingRow(
                            icon = AppIcons.Refresh,
                            badgeColor = palette.teal,
                            title = dev.previewUpdate,
                            description = if (updatePreviewLoading) dev.scanning else dev.previewUpdateDesc,
                            showChevron = true,
                            grouped = true,
                            onClick = {
                                if (!updatePreviewLoading) {
                                    updatePreviewLoading = true
                                    scope.launch {
                                        val info = withContext(Dispatchers.IO) { UpdateChecker.fetchLatest() }
                                        updatePreviewLoading = false
                                        if (info != null) {
                                            updatePreview = info
                                        } else {
                                            vm.showToast(dev.previewUpdateFailed)
                                        }
                                    }
                                }
                            }
                        )
                    },
                    {
                        SettingRow(
                            icon = AppIcons.VpnKey,
                            badgeColor = palette.indigo,
                            title = dev.keystoreStatus,
                            description = if (keystoreLoading) dev.scanning else dev.keystoreStatusDesc,
                            showChevron = true,
                            grouped = true,
                            onClick = {
                                showKeystore = true
                                keystoreLoading = true
                                keystoreStatus = null
                                scope.launch {
                                    keystoreStatus = KeystoreTools.status(context)
                                    keystoreLoading = false
                                }
                            }
                        )
                    },
                    {
                        SettingRow(
                            icon = AppIcons.Warning,
                            badgeColor = palette.orange,
                            title = dev.disableRootSecurity,
                            description = dev.disableRootSecurityDesc,
                            trailing = { DevStateText(settings.devDisableRootSecurity, dev) },
                            grouped = true,
                            onClick = {
                                if (settings.devDisableRootSecurity) {
                                    // Turning the restrictions back ON needs no ceremony.
                                    vm.setDevDisableRootSecurity(false)
                                } else {
                                    openCeremony("disable")
                                }
                            }
                        )
                    },
                    {
                        SettingRow(
                            icon = AppIcons.FileUpload,
                            badgeColor = palette.destructive,
                            title = dev.plaintextExport,
                            description = dev.plaintextExportDesc,
                            trailing = { DevStateText(settings.devPlaintextExport, dev) },
                            grouped = true,
                            onClick = {
                                if (settings.devPlaintextExport) {
                                    vm.setDevPlaintextExport(false)
                                } else {
                                    openCeremony("plaintext")
                                }
                            }
                        )
                    },
                    {
                        SettingRow(
                            icon = AppIcons.Refresh,
                            badgeColor = palette.purple,
                            title = dev.reencrypt,
                            description = if (reencrypting) dev.reencryptRunning else dev.reencryptDesc,
                            showChevron = true,
                            grouped = true,
                            onClick = { if (!reencrypting) openCeremony("reencrypt") }
                        )
                    },
                    {
                        SettingRow(
                            icon = AppIcons.Visibility,
                            badgeColor = palette.gray,
                            title = dev.hideFeatures,
                            description = dev.hideFeaturesDesc,
                            showChevron = true,
                            grouped = true,
                            onClick = { showHideList = true }
                        )
                    },
                    {
                        SettingRow(
                            icon = AppIcons.Info,
                            badgeColor = palette.green,
                            title = dev.detailedLogging,
                            description = dev.detailedLoggingDesc,
                            trailing = { DevStateText(settings.devDetailedLogging, dev) },
                            grouped = true,
                            onClick = { vm.setDevDetailedLogging(!settings.devDetailedLogging) }
                        )
                    }
                )
            )

            Spacer(Modifier.height(20.dp))

            IosGroupedList(
                rows = listOf(
                    {
                        SettingRow(
                            icon = AppIcons.ChevronLeft,
                            badgeColor = palette.destructive,
                            title = dev.exitDevMode,
                            description = dev.exitDevModeDesc,
                            destructive = true,
                            grouped = true,
                            onClick = { openCeremony("exit") }
                        )
                    }
                )
            )
        }
    }

    // ------------------------------------------------------------ report dialog

    if (showReport) {
        val report = rootReport
        IosAlertDialog(
            title = dev.reportTitle,
            actions = listOfNotNull(
                if (report != null) {
                    IosDialogAction(
                        label = dev.copy,
                        onClick = {
                            val text = buildString {
                                appendLine("Osmium root report")
                                appendLine("checkedAt=${report.checkedAt}")
                                report.checks.forEach { s ->
                                    val status = if (s.hit) s.severity.name else "PASS"
                                    appendLine(
                                        "${s.id} $status" +
                                            if (s.detail.isNotBlank()) " detail=${s.detail}" else ""
                                    )
                                }
                            }
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Osmium root report", text))
                            vm.showToast(dev.copied)
                        }
                    )
                } else null,
                IosDialogAction(
                    label = dev.close,
                    bold = true,
                    onClick = { showReport = false }
                )
            )
        ) {
            if (report == null) {
                Text(dev.reportEmpty, style = MaterialTheme.typography.bodyMedium, color = iosPalette.secondaryLabel)
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = dev.reportHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = iosPalette.secondaryLabel
                    )
                    Spacer(Modifier.height(4.dp))
                    report.checks.forEach { s ->
                        Row(modifier = Modifier.padding(vertical = 2.dp)) {
                            Text(
                                text = if (s.hit) dev.hitLabel else dev.missLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = integrityStatusColor(s.hit, s.severity),
                                modifier = Modifier.width(58.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                // A quiet check reads PASS — the severity
                                // classes are firing weights, not verdicts
                                // for checks that did not fire.
                                val status = if (s.hit) s.severity.name else "PASS"
                                Text(
                                    text = "${integrityCheckTitle(s.id)}  [$status]",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = integrityStatusColor(s.hit, s.severity)
                                )
                                if (s.detail.isNotBlank()) {
                                    Text(
                                        text = s.detail,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = iosPalette.secondaryLabel
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------- keystore dialog

    if (showKeystore) {
        val ks = keystoreStatus
        IosAlertDialog(
            title = dev.keystoreStatus,
            actions = listOf(
                IosDialogAction(
                    label = dev.close,
                    bold = true,
                    onClick = { showKeystore = false }
                )
            )
        ) {
            if (ks == null) {
                Text(dev.scanning, style = MaterialTheme.typography.bodyMedium, color = iosPalette.secondaryLabel)
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    KvRow(dev.ksAlias, ks.alias)
                    if (ks.present) {
                        val level = buildString {
                            append(ks.securityLevel ?: "—")
                            ks.keySize?.let {
                                append(" · ")
                                append(it)
                                append(" bit")
                            }
                        }
                        KvRow(dev.ksSecurityLevel, level)
                    } else {
                        KvRow(dev.ksPresent, dev.ksMissing)
                    }
                    KvRow(dev.ksSelfTest, if (ks.roundtripOk == true) dev.ksOk else dev.ksFail)
                    KvRow(
                        dev.ksDbFields,
                        "${ks.rowsOk}/${ks.accountCount} · " +
                            if (ks.rowsOk == ks.accountCount) dev.ksAllEncrypted else dev.ksIssuesFound
                    )
                }
            }
        }
    }

    // ------------------------------------------------------- hide entries dialog

    if (showHideList) {
        val current = settings.devHiddenFeatures
        var checked by remember { mutableStateOf(current) }
        IosAlertDialog(
            title = dev.hideFeatures,
            actions = listOf(
                IosDialogAction(
                    label = dev.cancel,
                    onClick = { showHideList = false }
                ),
                IosDialogAction(
                    label = dev.confirm,
                    bold = true,
                    onClick = {
                        vm.setDevHiddenFeatures(checked)
                        vm.showToast(dev.hideSaved)
                        showHideList = false
                    }
                )
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = dev.hideHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = iosPalette.secondaryLabel
                )
                Spacer(Modifier.height(8.dp))
                HIDEABLE_ITEMS.forEach { (id, labelRes) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                checked = if (id in checked) checked - id else checked + id
                            }
                            .padding(vertical = 2.dp)
                    ) {
                        Checkbox(
                            checked = id in checked,
                            onCheckedChange = { on ->
                                checked = if (on) checked + id else checked - id
                            },
                            colors = CheckboxDefaults.colors(checkedColor = iosPalette.accent)
                        )
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = iosPalette.label
                        )
                    }
                }
            }
        }
    }

    // Developer preview of the update dialog (release notes of the newest
    // GitHub release), so the changelog rendering can be checked without
    // waiting for a release that is newer than this build.
    updatePreview?.let { info ->
        UpdateAvailableDialog(
            tag = info.tag,
            notes = info.notes,
            url = info.url,
            onOpenReleasePage = { url ->
                updatePreview = null
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                } catch (_: Exception) {
                    vm.showToast(context.getString(R.string.no_browser))
                }
            },
            onDismiss = { updatePreview = null }
        )
    }

    // ---------------------------------------------------------------- ceremony

    val target = ceremony
    if (target != null && !showPinEntry) {
        when (ceremonyStage) {
            0 -> IosAlertDialog(
                title = dev.verifyTitle,
                actions = listOf(
                    IosDialogAction(
                        label = dev.cancel,
                        onClick = { resetCeremony() }
                    )
                )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (onRequireBiometric != null) {
                        DevOptionRow(AppIcons.Fingerprint, stringResource(R.string.verify_biometric)) {
                            onRequireBiometric { afterAuth() }
                        }
                    }
                    if (onRequireCredential != null) {
                        if (onRequireBiometric != null) IosHairline(startInset = 32.dp)
                        DevOptionRow(AppIcons.Security, stringResource(R.string.verify_credential)) {
                            onRequireCredential { afterAuth() }
                        }
                    }
                    if (vm.hasLocalPin()) {
                        if (onRequireBiometric != null || onRequireCredential != null) IosHairline(startInset = 32.dp)
                        DevOptionRow(AppIcons.Keyboard, stringResource(R.string.verify_pin)) {
                            pinError = null
                            showPinEntry = true
                        }
                    }
                }
            }

            1 -> IosAlertDialog(
                title = dev.disclaimerTitle,
                actions = listOf(
                    IosDialogAction(
                        label = dev.cancel,
                        onClick = { resetCeremony() }
                    ),
                    IosDialogAction(
                        label = dev.continueLabel,
                        bold = true,
                        enabled = disclaimerAccepted,
                        onClick = { ceremonyStage = 2 }
                    )
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = dev.disclaimerBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = iosPalette.secondaryLabel
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { disclaimerAccepted = !disclaimerAccepted }
                    ) {
                        Checkbox(
                            checked = disclaimerAccepted,
                            onCheckedChange = { disclaimerAccepted = it },
                            colors = CheckboxDefaults.colors(checkedColor = iosPalette.accent)
                        )
                        Text(
                            text = dev.disclaimerAccept,
                            style = MaterialTheme.typography.bodySmall,
                            color = iosPalette.label
                        )
                    }
                }
            }

            2 -> {
                val phrase = ceremonyPhrase()
                IosAlertDialog(
                    title = dev.phraseTitle,
                    actions = listOf(
                        IosDialogAction(
                            label = dev.cancel,
                            onClick = { resetCeremony() }
                        ),
                        IosDialogAction(
                            label = dev.enable,
                            bold = true,
                            onClick = {
                                if (phraseInput.trim() == phrase) finishCeremony() else phraseError = true
                            }
                        )
                    )
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = dev.phraseInstruction,
                            style = MaterialTheme.typography.bodySmall,
                            color = iosPalette.secondaryLabel
                        )
                        Text(
                            text = phrase,
                            style = MaterialTheme.typography.titleMedium,
                            color = iosPalette.label
                        )
                        IosTextField(
                            value = phraseInput,
                            onValueChange = {
                                phraseInput = it
                                phraseError = false
                            },
                            singleLine = true,
                            isError = phraseError
                        )
                        if (phraseError) {
                            Text(
                                text = dev.phraseMismatch,
                                style = MaterialTheme.typography.labelSmall,
                                color = iosPalette.destructive
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPinEntry) {
        PinVerifyScreen(
            title = stringResource(R.string.pin_verify_title),
            subtitle = stringResource(R.string.pin_verify_subtitle),
            error = pinError,
            remainingAttempts = vm.remainingAttempts(),
            onVerify = { pin ->
                if (vm.onPinEntered(pin)) {
                    showPinEntry = false
                    afterAuth()
                } else {
                    pinError = context.getString(R.string.pin_wrong)
                    vm.checkSelfDestructPin(pin)
                }
            },
            onCancel = { showPinEntry = false }
        )
    }
}

/** Rows the "hide settings entries" tool can hide (id → label resource). */
private val HIDEABLE_ITEMS: List<Pair<String, Int>> = listOf(
    "theme" to R.string.theme_mode,
    "dynamicColor" to R.string.dynamic_color,
    "fontFamily" to R.string.font_family_title,
    "fontSize" to R.string.font_size_title,
    "haptic" to R.string.haptic_title,
    "predictiveBack" to R.string.predictive_back_title,
    "sort" to R.string.sort_mode,
    "tags" to R.string.tags_title,
    "language" to R.string.language,
    "gate" to R.string.gate_on_open,
    "screenshots" to R.string.allow_screenshots,
    "hideCodes" to R.string.hide_codes,
    "timeOffset" to R.string.time_offset,
    AppSettings.HIDDEN_FEATURE_INTEGRITY to R.string.integrity_entry_title,
    "verifySettings" to R.string.verify_settings_title,
    "pin" to R.string.settings_pin,
    "destroy" to R.string.settings_destroy,
    "thirdparty" to R.string.thirdparty_import_title,
    "export" to R.string.export_vault,
    "import" to R.string.import_vault,
    "lan" to R.string.lan_transfer_title,
    "webdav" to R.string.webdav_title,
    "autobackup" to R.string.auto_backup_title,
    "log" to R.string.export_log,
    "manual" to R.string.manual_title,
    "updates" to R.string.update_settings_title
)

@Composable
private fun DevStateText(on: Boolean, dev: DevStrings) {
    Text(
        text = if (on) dev.on else dev.off,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun DevOptionRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 12.dp)
        )
    }
}

@Composable
private fun KvRow(label: String, value: String) {
    Row(modifier = Modifier.padding(vertical = 2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(150.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
    }
}
