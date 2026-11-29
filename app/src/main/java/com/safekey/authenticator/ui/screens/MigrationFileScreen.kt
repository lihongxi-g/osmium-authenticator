package com.safekey.authenticator.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.safekey.authenticator.MainViewModel
import com.safekey.authenticator.R
import com.safekey.authenticator.SafeKeyApp
import com.safekey.authenticator.icons.IconRenderer
import com.safekey.authenticator.model.VaultAccount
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
                notice = if (skippedExportIcons == 0) context.getString(R.string.secure_migration_saved)
                else context.getString(R.string.secure_migration_icons_skipped, skippedExportIcons)
                vm.showToast(context.getString(R.string.secure_migration_saved))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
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
                notice = errorMessage(e)
            } finally {
                busy = false
            }
        }
    }

    fun startExport(password: String) {
        val ids = selected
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

    Scaffold(topBar = { SimpleTopBar(stringResource(R.string.secure_migration_title), onBack = onBack) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            notice?.let { message -> item { Text(message, style = MaterialTheme.typography.bodyMedium) } }
            if (busy) item { Text(stringResource(R.string.loading), style = MaterialTheme.typography.bodyMedium) }
            val current = preview
            if (current == null) {
                item {
                    Button(enabled = !busy, onClick = {
                        notice = null
                        vm.setTransferPickerActive(true)
                        try { loadFile.launch(arrayOf("*/*")) }
                        catch (e: Exception) {
                            vm.setTransferPickerActive(false)
                            notice = errorMessage(e)
                        }
                    }) { Text(stringResource(R.string.secure_migration_import)) }
                }
                item {
                    Text(stringResource(R.string.secure_migration_pick_accounts), style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(enabled = !busy && visible.isNotEmpty(), onClick = { selected = visible.map { it.id }.toSet() }) {
                            Text(stringResource(R.string.secure_migration_select_all))
                        }
                        Button(enabled = !busy && selected.isNotEmpty(), onClick = { exportPassword = MigrationFile.newPassword() }) {
                            Text(stringResource(R.string.secure_migration_export))
                        }
                    }
                }
                items(visible, key = { it.id }) { account ->
                    MigrationChoice(account.issuer, account.label, account.id in selected, !busy) { checked ->
                        selected = if (checked) selected + account.id else selected - account.id
                    }
                }
            } else {
                item {
                    Text(stringResource(R.string.secure_migration_preview), style = MaterialTheme.typography.titleMedium)
                    if (current.skippedIcons > 0) Text(stringResource(R.string.secure_migration_icons_skipped, current.skippedIcons))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(enabled = !busy, onClick = { preview = null; importSelected = emptySet(); notice = null }) {
                            Text(stringResource(R.string.cancel))
                        }
                        Button(enabled = !busy && importSelected.isNotEmpty(), onClick = {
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
                                    notice = errorMessage(e)
                                } finally {
                                    busy = false
                                }
                            }
                        }) { Text(stringResource(R.string.fileimport_import_button)) }
                    }
                }
                items(current.accounts.size) { index ->
                    val account = current.accounts[index]
                    MigrationChoice(account.issuer, account.label, index in importSelected, !busy) { checked ->
                        importSelected = if (checked) importSelected + index else importSelected - index
                    }
                }
            }
        }
    }

    exportPassword?.let { password ->
        AlertDialog(
            properties = secureDialog,
            onDismissRequest = { exportPassword = null },
            title = { Text(stringResource(R.string.secure_migration_password)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.secure_migration_password_note))
                    Text(password, style = MaterialTheme.typography.titleMedium)
                }
            },
            confirmButton = { TextButton(onClick = { startExport(password) }) { Text(stringResource(R.string.secure_migration_save_file)) } },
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
private fun MigrationChoice(issuer: String, label: String, checked: Boolean, enabled: Boolean, change: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, enabled = enabled, role = Role.Checkbox, onValueChange = change)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
        Column {
            Text(issuer.ifBlank { label }, style = MaterialTheme.typography.bodyLarge)
            if (issuer.isNotBlank() && label.isNotBlank()) Text(label, style = MaterialTheme.typography.bodySmall)
        }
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
