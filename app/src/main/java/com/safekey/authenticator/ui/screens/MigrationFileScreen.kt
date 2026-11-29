package com.safekey.authenticator.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.safekey.authenticator.MainViewModel
import com.safekey.authenticator.R
import com.safekey.authenticator.SafeKeyApp
import com.safekey.authenticator.icons.IconRenderer
import com.safekey.authenticator.model.Account
import com.safekey.authenticator.security.ClipboardHelper
import com.safekey.authenticator.ui.components.AccountIcon
import com.safekey.authenticator.ui.components.AppIcons
import com.safekey.authenticator.security.MigrationFile
import com.safekey.authenticator.ui.components.SimpleTopBar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Base64

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MigrationFileScreen(vm: MainViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val repository = (context.applicationContext as SafeKeyApp).accountRepository
    val scope = rememberCoroutineScope()
    val accounts by vm.accounts.collectAsState()
    val visible = remember(accounts) { accounts.filterNot { it.hidden } }
    val visibleIds = remember(visible) { visible.map { it.id }.toSet() }
    var selected by remember { mutableStateOf(emptySet<String>()) }
    var importSelected by remember { mutableStateOf(emptySet<Int>()) }
    var preview by remember { mutableStateOf<MigrationFile.Result?>(null) }
    var importFile by remember { mutableStateOf<ByteArray?>(null) }
    var inputPassword by remember { mutableStateOf("") }
    var exportPassword by remember { mutableStateOf<String?>(null) }
    var pendingOutput by remember { mutableStateOf<ByteArray?>(null) }
    var skippedExportIcons by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var noticeIsError by remember { mutableStateOf(false) }
    val secureDialog = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn)

    fun errorMessage(e: Exception): String = context.getString(when ((e as? MigrationFile.Failure)?.reason) {
        MigrationFile.Error.AUTHENTICATION -> R.string.secure_migration_error_password
        MigrationFile.Error.MEMORY -> R.string.secure_migration_error_memory
        MigrationFile.Error.TOO_LARGE -> R.string.secure_migration_error_size
        MigrationFile.Error.VERSION -> R.string.secure_migration_error_version
        MigrationFile.Error.ACCOUNT -> R.string.secure_migration_error_account
        MigrationFile.Error.FORMAT -> R.string.secure_migration_error_format
        null -> R.string.secure_migration_error_io
    })

    val saveFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        vm.setTransferPickerActive(false)
        val bytes = pendingOutput
        pendingOutput = null
        if (uri == null || bytes == null) {
            busy = false
            bytes?.fill(0)
        } else scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(bytes) }
                        ?: throw IllegalStateException()
                }
                noticeIsError = false
                notice = if (skippedExportIcons == 0) context.getString(R.string.secure_migration_saved)
                else context.getString(R.string.secure_migration_icons_skipped, skippedExportIcons)
                vm.showToast(context.getString(R.string.secure_migration_saved))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                noticeIsError = true
                notice = errorMessage(e)
            } finally {
                bytes.fill(0)
                busy = false
            }
        }
    }

    val loadFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        vm.setTransferPickerActive(false)
        if (uri != null) scope.launch {
            busy = true
            notice = null
            try {
                importFile = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { MigrationFile.readFile(it) }
                        ?: throw IllegalStateException()
                }
                inputPassword = ""
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                noticeIsError = true
                notice = errorMessage(e)
            } finally {
                busy = false
            }
        }
    }

    fun startExport(password: String) {
        val ids = selected.intersect(visibleIds)
        exportPassword = null
        notice = null
        busy = true
        scope.launch {
            val passwordChars = password.toCharArray()
            try {
                val exported = withContext(Dispatchers.Default) {
                    val result = repository.exportVault(selectedAccountIds = ids)
                    if (result.dropped != 0 || result.vault.accounts.size != ids.size) {
                        throw MigrationFile.Failure(MigrationFile.Error.ACCOUNT)
                    }
                    val source = result.vault.accounts
                    var skipped = 0
                    val normalized = source.map { item ->
                        if (item.icon.isBlank()) item else {
                            val icon = Base64.getDecoder().decode(item.icon)
                            val png = try { IconRenderer.prepareForStorage(icon, item.iconMime) }
                            finally { icon.fill(0) }
                            if (png == null) {
                                skipped++
                                item.copy(icon = "", iconMime = "")
                            } else {
                                val encoded = try { Base64.getEncoder().encodeToString(png.bytes) }
                                finally { png.bytes.fill(0) }
                                item.copy(icon = encoded, iconMime = png.mime)
                            }
                        }
                    }
                    MigrationFile.encrypt(normalized, passwordChars) to skipped
                }
                pendingOutput = exported.first
                skippedExportIcons = exported.second
                vm.setTransferPickerActive(true)
                saveFile.launch("osmium-migration.osmium")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                pendingOutput?.fill(0)
                pendingOutput = null
                vm.setTransferPickerActive(false)
                noticeIsError = true
                notice = errorMessage(e)
                busy = false
            } finally {
                passwordChars.fill('\u0000')
            }
        }
    }

    fun decryptFile(bytes: ByteArray) {
        val password = inputPassword.toCharArray()
        inputPassword = ""
        notice = null
        busy = true
        scope.launch {
            try {
                val decoded = withContext(Dispatchers.Default) {
                    val result = MigrationFile.decrypt(bytes, password)
                    var skipped = result.skippedIcons
                    val normalized = result.accounts.map { item ->
                        if (item.icon.isBlank()) item else {
                            val png = MigrationFile.readIcon(item.icon)
                            val clean = png?.let { rasterForImport(it) }
                            png?.fill(0)
                            if (clean == null) {
                                skipped++
                                item.copy(icon = "", iconMime = "")
                            } else item.copy(icon = clean)
                        }
                    }
                    MigrationFile.Result(normalized, skipped)
                }
                bytes.fill(0)
                importFile = null
                importSelected = decoded.accounts.indices.toSet()
                preview = decoded
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                noticeIsError = true
                notice = errorMessage(e)
                if ((e as? MigrationFile.Failure)?.reason != MigrationFile.Error.AUTHENTICATION) {
                    bytes.fill(0)
                    importFile = null
                }
            } finally {
                password.fill('\u0000')
                busy = false
            }
        }
    }

    val current = preview
    val selectionCount = if (current == null) selected.count { it in visibleIds } else importSelected.size
    Scaffold(topBar = { SimpleTopBar(stringResource(R.string.secure_migration_title), onBack = onBack) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            ) {
                item(key = "heading") {
                    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            stringResource(if (current == null) R.string.secure_migration_pick_accounts else R.string.secure_migration_preview),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        if (current == null && visible.isEmpty()) {
                            Text(stringResource(R.string.secure_migration_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (current != null && current.skippedIcons > 0) {
                            Text(stringResource(R.string.secure_migration_icons_skipped, current.skippedIcons), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (current == null) {
                    if (visible.isNotEmpty()) item(key = "selectAll") {
                        val all = selectionCount == visible.size
                        TextButton(enabled = !busy, onClick = { selected = if (all) emptySet() else visibleIds }) {
                            Text(stringResource(if (all) R.string.secure_migration_clear_selection else R.string.select_all))
                        }
                        HorizontalDivider()
                    }
                    items(visible, key = { "account-" + it.id }) { account ->
                        MigrationChoice(account, account.id in selected, !busy) { checked ->
                            selected = if (checked) selected + account.id else selected - account.id
                        }
                        HorizontalDivider()
                    }
                } else {
                    items(current.accounts.size, key = { "incoming-$it" }) { index ->
                        val entry = current.accounts[index]
                        val account = remember(entry, index) {
                            Account(
                                id = "incoming-$index", issuer = entry.issuer, label = entry.label,
                                secret = "", algorithm = entry.algorithm, digits = entry.digits,
                                period = entry.period, sortOrder = 0, createdAt = 0, updatedAt = 0,
                                icon = entry.icon.takeIf { it.isNotEmpty() }?.let { Base64.getDecoder().decode(it) },
                                iconMime = entry.iconMime,
                            )
                        }
                        MigrationChoice(account, index in importSelected, !busy) { checked ->
                            importSelected = if (checked) importSelected + index else importSelected - index
                        }
                        HorizontalDivider()
                    }
                }
            }
            HorizontalDivider()
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        notice?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = if (noticeIsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(stringResource(R.string.secure_migration_selected, selectionCount), style = MaterialTheme.typography.labelLarge)
                        if (current == null) {
                            Button(
                                enabled = !busy && selectionCount > 0,
                                onClick = { exportPassword = MigrationFile.newPassword() },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(stringResource(R.string.secure_migration_export)) }
                            OutlinedButton(
                                enabled = !busy,
                                onClick = {
                                    notice = null
                                    vm.setTransferPickerActive(true)
                                    try {
                                        loadFile.launch(arrayOf("*/*"))
                                    } catch (e: Exception) {
                                        vm.setTransferPickerActive(false)
                                        noticeIsError = true
                                        notice = errorMessage(e)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(stringResource(R.string.secure_migration_import)) }
                        } else {
                            Button(
                                enabled = !busy && importSelected.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    val chosen = current.accounts.filterIndexed { index, _ -> index in importSelected }
                                    busy = true
                                    notice = null
                                    scope.launch {
                                        try {
                                            withContext(Dispatchers.IO) { repository.applyImport(chosen, emptyList()) }
                                            preview = null
                                            importSelected = emptySet()
                                            vm.showToast(context.getString(R.string.import_done, chosen.size))
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: Exception) {
                                            noticeIsError = true
                                            notice = errorMessage(e)
                                        } finally {
                                            busy = false
                                        }
                                    }
                                },
                            ) { Text(stringResource(R.string.fileimport_import_button)) }
                            TextButton(enabled = !busy, onClick = {
                                preview = null
                                importSelected = emptySet()
                                notice = null
                            }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.cancel)) }
                        }
                    }
                }
            }
        }
    }

    exportPassword?.let { password ->
        var copied by remember(password) { mutableStateOf(false) }
        AlertDialog(
            properties = secureDialog,
            onDismissRequest = { exportPassword = null },
            icon = { Icon(AppIcons.VpnKey, contentDescription = null) },
            title = { Text(stringResource(R.string.secure_migration_password)) },
            text = {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(stringResource(R.string.secure_migration_password_note))
                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(password, style = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace))
                            OutlinedButton(
                                onClick = {
                                    copied = ClipboardHelper.copySensitive(context, password)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(AppIcons.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text(stringResource(if (copied) R.string.secure_migration_copied else R.string.secure_migration_copy_password))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { Button(onClick = { startExport(password) }) { Text(stringResource(R.string.secure_migration_save_file)) } },
            dismissButton = { TextButton(onClick = { exportPassword = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    importFile?.let { bytes ->
        fun cancel() {
            if (busy) return
            bytes.fill(0)
            importFile = null
            inputPassword = ""
        }
        AlertDialog(
            properties = secureDialog,
            onDismissRequest = { cancel() },
            title = { Text(stringResource(R.string.secure_migration_password)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = inputPassword,
                        onValueChange = { if (it.length <= 1024) inputPassword = it },
                        enabled = !busy,
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    notice?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(enabled = inputPassword.isNotEmpty() && !busy, onClick = { decryptFile(bytes) }) {
                    Text(stringResource(R.string.secure_migration_open))
                }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { cancel() }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun MigrationChoice(account: Account, checked: Boolean, enabled: Boolean, change: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, enabled = enabled, role = Role.Checkbox, onValueChange = change)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            AccountIcon(account, fallbackLetter = true)
        }
        Column(Modifier.weight(1f)) {
            Text(account.issuer.ifBlank { account.label }, style = MaterialTheme.typography.bodyLarge)
            if (account.issuer.isNotBlank() && account.label.isNotBlank()) {
                Text(account.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

/** All bytes have already passed the pure PNG header and size checks. */
private fun rasterForImport(bytes: ByteArray): String? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outMimeType != "image/png" || bounds.outWidth !in 1..256 || bounds.outHeight !in 1..256) return null
        // The PNG-only migration field must not use the image renderer's SVG sniffing.
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        try {
            val output = ByteArrayOutputStream()
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) return null
            val sanitized = output.toByteArray()
            try { Base64.getEncoder().encodeToString(sanitized) }
            finally { sanitized.fill(0) }
        } finally {
            bitmap.recycle()
        }
    } catch (_: Exception) {
        null
    } catch (_: OutOfMemoryError) {
        null
    }
}
