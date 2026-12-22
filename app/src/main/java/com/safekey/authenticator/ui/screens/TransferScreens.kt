package com.safekey.authenticator.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.safekey.authenticator.MainViewModel
import com.safekey.authenticator.R
import com.safekey.authenticator.model.VaultFile
import com.safekey.authenticator.repository.ImportPlan
import com.safekey.authenticator.security.BackupEncryptionLevel
import com.safekey.authenticator.security.KdfMemoryException
import com.safekey.authenticator.security.VaultFormatException
import com.safekey.authenticator.security.VaultIO
import com.safekey.authenticator.ui.components.IosGroupedCard
import com.safekey.authenticator.ui.components.IosHairline
import com.safekey.authenticator.ui.components.IosPrimaryButton
import com.safekey.authenticator.ui.components.IosSectionFooter
import com.safekey.authenticator.ui.components.IosTextField
import com.safekey.authenticator.ui.components.SimpleTopBar
import com.safekey.authenticator.ui.components.scrollBelowTopBar
import com.safekey.authenticator.ui.dev.DevStrings
import com.safekey.authenticator.ui.theme.iosPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportScreen(vm: MainViewModel, onDone: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by vm.settings.collectAsState()
    val dev = DevStrings.forContext(context)
    val palette = iosPalette
    val plaintextMode = settings.devPlaintextExport
    // Strength for this export, from Settings → Security. Restoring always
    // follows the file; the user may choose any level (the settings page
    // shows the memory risk) and a real OOM is reported as an export error.
    val securityLevel = BackupEncryptionLevel.fromId(settings.backupKdfExportLevel)
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var exporting by remember { mutableStateOf(false) }
    var pendingJson by remember { mutableStateOf<String?>(null) }
    var plainAccepted by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri: Uri? ->
        vm.setTransferPickerActive(false)
        scope.launch {
            try {
                val payload = pendingJson ?: error("No export payload")
                if (uri != null) withContext(Dispatchers.IO) { context.contentResolver.openOutputStream(uri)?.use { it.write(payload.toByteArray()) } ?: error("Cannot open output") }
                if (uri != null) {
                    vm.showToast(if (plaintextMode) dev.plainExportToast else context.getString(R.string.export_done))
                    onDone()
                }
            } catch (e: Exception) { error = context.getString(R.string.export_failed, e.message ?: "IOException") }
            exporting = false
        }
    }
    Scaffold(topBar = { SimpleTopBar(stringResource(R.string.export_vault), onBack) }) { padding ->
        Column(
            Modifier.fillMaxSize().scrollBelowTopBar(padding).padding(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (plaintextMode) {
                // Developer-mode plaintext export — warn on EVERY export.
                IosGroupedCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(dev.plainExportWarningTitle, style = MaterialTheme.typography.titleMedium, color = palette.destructive)
                        Text(dev.plainExportWarningBody, style = MaterialTheme.typography.bodyMedium, color = palette.destructive)
                        IosHairline()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable { plainAccepted = !plainAccepted }
                        ) {
                            Checkbox(
                                checked = plainAccepted,
                                onCheckedChange = { plainAccepted = it },
                                colors = CheckboxDefaults.colors(checkedColor = palette.accent)
                            )
                            Text(dev.plainExportAccept, color = palette.label)
                        }
                    }
                }
            } else {
                IosSectionFooter(text = stringResource(R.string.export_password_desc))
                IosGroupedCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IosTextField(
                            value = password,
                            onValueChange = { password = it; error = null },
                            placeholder = stringResource(R.string.export_password_hint),
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true
                        )
                        IosTextField(
                            value = confirm,
                            onValueChange = { confirm = it; error = null },
                            placeholder = stringResource(R.string.export_confirm_hint),
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            isError = error != null
                        )
                        error?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = palette.destructive)
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            IosPrimaryButton(
                text = stringResource(R.string.export_vault),
                enabled = !exporting && (!plaintextMode || plainAccepted),
                onClick = {
                    val pwError = if (plaintextMode) null else when { password.isEmpty() -> context.getString(R.string.error_password_empty); password.length < 8 -> context.getString(R.string.error_password_weak); password != confirm -> context.getString(R.string.error_password_mismatch); else -> null }
                    error = pwError
                    if (pwError == null) scope.launch {
                        exporting = true
                        try {
                            val json = withContext(Dispatchers.IO) {
                                val app = context.applicationContext as com.safekey.authenticator.SafeKeyApp
                                val pin = vm.pinManager.getPinHashForExport()
                                val export = app.accountRepository.exportVault(pin?.first ?: "", pin?.second ?: "")
                                if (export.dropped > 0) {
                                    error(
                                        "${export.dropped} accounts could not be decrypted — export aborted"
                                    )
                                }
                                if (plaintextMode) VaultIO.encodePlain(export.vault) else withContext(Dispatchers.Default) {
                                    VaultIO.encrypt(
                                        export.vault,
                                        password.toCharArray(),
                                        securityLevel
                                    )
                                }
                            }
                            pendingJson = json
                            vm.setTransferPickerActive(true)
                            try { launcher.launch(if (plaintextMode) "osmium-vault-plain.json" else "osmium-backup.json") }
                            catch (e: Exception) { vm.setTransferPickerActive(false); error = context.getString(R.string.export_failed, e.message ?: "Error") }
                        } catch (e: KdfMemoryException) {
                            error = context.getString(R.string.error_export_low_memory)
                            exporting = false
                        } catch (e: Exception) { error = context.getString(R.string.export_failed, e.message ?: "Error"); exporting = false }
                    }
                },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportScreen(vm: MainViewModel, onDone: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dev = DevStrings.forContext(context)
    val palette = iosPalette
    val settings by vm.settings.collectAsState()
    val devMode = settings.devModeEnabled
    var password by remember { mutableStateOf("") }
    // Developer-mode plaintext import: skip the backup password entirely.
    var plaintextImport by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var working by remember { mutableStateOf(false) }
    var vault by remember { mutableStateOf<VaultFile?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        vm.setTransferPickerActive(false)
        if (uri != null) scope.launch {
            working = true
            var bytes: ByteArray? = null
            try {
                val payload = withContext(Dispatchers.IO) { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("Cannot read") }
                bytes = payload
                vault = withContext(Dispatchers.Default) {
                    if (plaintextImport) VaultIO.decodePlain(payload)
                    else VaultIO.decrypt(
                        payload,
                        password.toCharArray()
                    )
                }
                error = null
            } catch (e: VaultFormatException) {
                val looksPlain = !plaintextImport && devMode && bytes?.let { VaultIO.isPlainVault(it) } == true
                error = when {
                    plaintextImport -> dev.plainImportError
                    looksPlain -> dev.plainImportDetected
                    e.needsNewerApp -> context.getString(R.string.error_import_needs_update)
                    e.outOfMemory -> context.getString(R.string.error_import_low_memory)
                    e.wrongPassword -> context.getString(R.string.error_import_wrong_password)
                    else -> context.getString(R.string.error_import_format)
                }
            } catch (_: Exception) {
                error = if (plaintextImport) dev.plainImportError else context.getString(R.string.error_import_format)
            }
            working = false
        }
    }
    Scaffold(topBar = { SimpleTopBar(stringResource(R.string.import_vault), onBack) }) { padding ->
        val parsed = vault
        if (parsed == null) Column(
            Modifier.fillMaxSize().scrollBelowTopBar(padding).padding(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (devMode) {
                // Developer-mode-only: import a file produced by plaintext export.
                IosGroupedCard {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable { plaintextImport = !plaintextImport; error = null }
                        ) {
                            Checkbox(
                                checked = plaintextImport,
                                onCheckedChange = { plaintextImport = it; error = null },
                                colors = CheckboxDefaults.colors(checkedColor = palette.accent)
                            )
                            Text(dev.plainImportLabel, color = palette.label)
                        }
                        if (plaintextImport) {
                            Text(
                                dev.plainImportHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.secondaryLabel,
                                modifier = Modifier.padding(start = 12.dp, bottom = 8.dp, end = 8.dp)
                            )
                        }
                    }
                }
            }
            if (!plaintextImport) {
                IosSectionFooter(text = stringResource(R.string.import_password_desc))
                IosGroupedCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IosTextField(
                            value = password,
                            onValueChange = { password = it; error = null },
                            placeholder = stringResource(R.string.export_password_hint),
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            isError = error != null
                        )
                        error?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = palette.destructive)
                        }
                    }
                }
            } else {
                error?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.destructive,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            IosPrimaryButton(
                text = stringResource(R.string.import_vault),
                enabled = !working && (plaintextImport || password.isNotEmpty()),
                onClick = {
                    vm.setTransferPickerActive(true)
                    try { launcher.launch(arrayOf("*/*")) }
                    catch (e: Exception) { vm.setTransferPickerActive(false); vm.showToast(e.message ?: "Error") }
                },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        } else Box(Modifier.fillMaxSize().padding(padding)) {
            VaultImportFlow(vm, parsed, onDone) { vault = null; error = null }
        }
    }
}

@Composable
fun VaultImportFlow(vm: MainViewModel, vault: VaultFile, onDone: () -> Unit, onBackToPassword: () -> Unit) {
    val context = LocalContext.current
    val palette = iosPalette
    var plan by remember(vault) { mutableStateOf<ImportPlan?>(null) }
    var selected by remember(vault) { mutableStateOf<Set<Int>?>(null) }
    var working by remember { mutableStateOf(false) }
    var pinPending by remember(vault) { mutableStateOf(if (vault.pinSalt.isNotEmpty() || vm.hasLocalPin()) vault else null) }
    var pinError by remember { mutableStateOf<String?>(null) }

    fun prepare() {
        vm.prepareImport(vault.tags, vault.accounts) { plan = it }
        selected = null
    }
    LaunchedEffect(vault) { if (pinPending == null) prepare() }

    pinPending?.let { pending ->
        PinVerifyScreen(
            title = stringResource(R.string.import_pin_title), subtitle = stringResource(R.string.import_pin_desc), error = pinError, remainingAttempts = vm.remainingAttempts(),
            onVerify = { pin ->
                // A foreign/corrupt file could carry malformed pin data —
                // verification must degrade to "wrong PIN", never crash.
                val ok = try {
                    if (pending.pinSalt.isNotEmpty()) {
                        vm.verifyImportPin(pin, pending.pinSalt, pending.pinHash)
                    } else {
                        // Counting path (onPinEntered, not verifyLocalPin): the
                        // app-PIN gate has to feed the failure counter, or the
                        // self-destruct threshold can be bypassed by guessing here.
                        vm.onPinEntered(pin)
                    }
                } catch (_: Exception) {
                    false
                }
                if (ok) { pinPending = null; prepare() } else { vm.checkSelfDestructPin(pin); pinError = context.getString(R.string.pin_wrong) }
            },
            onCancel = onBackToPassword
        )
        return
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val current = plan ?: run { Spacer(Modifier.height(4.dp)); return@Column }
        Column(modifier = Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.import_preview_title, current.total), style = MaterialTheme.typography.titleLarge, color = palette.label)
            Text(stringResource(R.string.import_preview_desc), style = MaterialTheme.typography.bodyMedium, color = palette.secondaryLabel)
        }
        val all = current.toAdd + current.toUpdate.map { it.second }
        if (all.isNotEmpty()) {
            IosGroupedCard {
                all.forEachIndexed { index, account ->
                    val checked = selected?.contains(index) ?: true
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                val set = selected ?: all.indices.toSet()
                                selected = if (checked) set - index else set + index
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { isOn ->
                                val set = selected ?: all.indices.toSet()
                                selected = if (isOn) set + index else set - index
                            },
                            colors = CheckboxDefaults.colors(checkedColor = palette.accent)
                        )
                        Column(Modifier.weight(1f).padding(start = 4.dp, end = 8.dp)) {
                            Text(account.issuer.ifBlank { account.label }, style = MaterialTheme.typography.bodyLarge, color = palette.label)
                            Text(account.label, style = MaterialTheme.typography.bodySmall, color = palette.secondaryLabel)
                        }
                    }
                    if (index < all.lastIndex) IosHairline(startInset = 52.dp)
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        IosPrimaryButton(
            text = stringResource(R.string.confirm),
            enabled = !working && (selected?.isNotEmpty() ?: true),
            onClick = {
                working = true
                val chosen = selected ?: all.indices.toSet()
                val add = current.toAdd.filterIndexed { i, _ -> i in chosen }.map { it.copy(tagIds = vm.remapImportedTagIds(it.tagIds).toList()) }
                val update = current.toUpdate.filterIndexed { i, _ -> current.toAdd.size + i in chosen }.map { (account, incoming) -> account to incoming.copy(tagIds = vm.remapImportedTagIds(incoming.tagIds).toList()) }
                vm.applyImport(add, update) { count -> vm.showToast(context.getString(R.string.import_done, count)); onDone() }
            },
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            TextButton(onClick = onBackToPassword) {
                Text(stringResource(R.string.cancel), color = palette.accent)
            }
        }
    }
}

