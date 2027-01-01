package com.safekey.authenticator.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import com.safekey.authenticator.ui.components.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safekey.authenticator.MainViewModel
import com.safekey.authenticator.R
import com.safekey.authenticator.data.AppSettings
import com.safekey.authenticator.model.Account
import com.safekey.authenticator.security.ClipboardHelper
import com.safekey.authenticator.ui.components.AppIcons
import com.safekey.authenticator.ui.components.IconButtonCompat
import com.safekey.authenticator.ui.components.SimpleTopBar
import com.safekey.authenticator.ui.components.scrollBelowTopBar
import com.safekey.authenticator.ui.components.rememberCodeReveal
import com.safekey.authenticator.ui.theme.LocalFontScale
import com.safekey.authenticator.ui.theme.monospaceFamily

/**
 * Account detail. Viewing the raw secret and editing the account are both
 * protected: biometric / system credential / Osmium PIN, any one passes.
 * Entering the self-destruct PIN in the PIN prompt still destroys all data.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    vm: MainViewModel,
    accountId: String,
    onEdit: (Account) -> Unit,
    onDeleted: () -> Unit,
    onBack: () -> Unit,
    onShare: (Account) -> Unit = {},
    onRequireBiometric: ((onSuccess: () -> Unit) -> Unit)? = null,
    onRequireCredential: ((onSuccess: () -> Unit) -> Unit)? = null
) {
    val uiList by vm.accountUiList.collectAsState()
    val settings by vm.settings.collectAsState()
    val ui = uiList.firstOrNull { it.account.id == accountId }
    val context = LocalContext.current
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showSecret by remember { mutableStateOf(false) }
    // Hidden codes: tap once to read the digits in place, tap again to copy.
    val codeReveal = rememberCodeReveal()
    // null | "view" | "edit" — protected action awaiting verification
    var pendingAction by remember { mutableStateOf<String?>(null) }
    var pinMode by remember { mutableStateOf(false) }
    var pinError by remember { mutableStateOf<String?>(null) }
    val hasPin = vm.hasLocalPin()

    val account = ui?.account

    fun executeAction(action: String) {
        when (action) {
            "view" -> showSecret = true
            "edit" -> account?.let { onEdit(it) }
            "delete" -> showDeleteDialog = true
            "share" -> account?.let { onShare(it) }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                SimpleTopBar(
                    title = stringResource(R.string.account_detail),
                    onBack = onBack,
                    actions = {
                        if (account != null) {
                            val locked = settings.hideCodes
                            IconButtonCompat(
                                icon = AppIcons.Edit,
                                contentDescription = stringResource(R.string.edit),
                                onClick = {
                                    if (!locked) pendingAction = "edit"
                                },
                                tint = if (locked) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            IconButtonCompat(
                                icon = AppIcons.Delete,
                                contentDescription = stringResource(R.string.delete),
                                onClick = {
                                    if (!locked) pendingAction = "delete"
                                },
                                tint = if (locked) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
            }
        ) { padding ->
            if (account == null || ui == null) return@Scaffold
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .scrollBelowTopBar(padding)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = account.displayTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = account.displaySubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(24.dp))

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val codeMasked = settings.hideCodes && !codeReveal.revealed
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClickLabel = stringResource(
                                if (codeMasked) R.string.tap_to_reveal else R.string.copy_code
                            )) {
                                if (codeMasked) {
                                    codeReveal.show()
                                } else {
                                    ClipboardHelper.copy(context, ui.code)
                                    vm.incrementCopyCount(account.id)
                                    vm.showToast(context.getString(R.string.code_copied))
                                }
                            }
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // The code is the one piece of text that must never be
                        // cut, so it does not ride a type token: it gets its own
                        // size, capped by the width actually available.
                        val codeText =
                            if (codeMasked) "\u2022\u2022\u2022\u2022\u2022\u2022" else ui.code
                        val fontScale = LocalFontScale.current
                        val chars = codeText.length.coerceAtLeast(1)
                        BoxWithConstraints(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            // Monospace advance is ~0.62em; the 4sp tracking adds
                            // 4/36em per gap. Fitting in sp lets the system font
                            // scale and the density cancel out.
                            val emUnits = chars * 0.62f + (chars - 1) * (4f / 36f)
                            val fit = with(LocalDensity.current) { (maxWidth / emUnits).toSp() }
                            val base = 36.sp * fontScale
                            // TextUnit is not Comparable; both values are sp here,
                            // so comparing the numbers is the same thing.
                            val size = if (fit.value < base.value) fit else base
                            Text(
                                text = codeText,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = monospaceFamily,
                                    textDirection = TextDirection.Ltr,
                                    fontSize = size,
                                    letterSpacing = 4.sp * fontScale
                                ),
                                color = if (ui.remainingSeconds <= 5) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        if (ui.isHotp) {
                            Text(
                                text = stringResource(R.string.hotp_counter, account.counter),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = {
                                    vm.incrementCounter(account.id)
                                }
                            ) {
                                Text(stringResource(R.string.hotp_next))
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.seconds_remaining, ui.remainingSeconds),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (codeMasked) AppIcons.Visibility else AppIcons.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(
                                    if (codeMasked) R.string.tap_to_reveal else R.string.copy_code
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    text = if (account.isHotp)
                        stringResource(R.string.hotp_params, account.algorithm, account.digits)
                    else
                        stringResource(R.string.totp_params, account.algorithm, account.digits, account.period),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(24.dp))
                if (!showSecret) {
                    OutlinedButton(
                        onClick = {
                            if (settings.hideCodes) {
                                vm.showToast(context.getString(R.string.hide_codes_blocks_secret))
                            } else {
                                pendingAction = "view"
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !settings.hideCodes
                    ) {
                        Icon(
                            imageVector = AppIcons.Visibility,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.show_secret),
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                } else {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.secret_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = account.secret,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = monospaceFamily,
                                        textDirection = TextDirection.Ltr
                                    ),
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButtonCompat(
                                icon = AppIcons.ContentCopy,
                                contentDescription = stringResource(R.string.copy_code),
                                onClick = {
                                    ClipboardHelper.copy(context, account.secret)
                                    vm.showToast(context.getString(R.string.code_copied))
                                },
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
                OutlinedButton(
                    onClick = {
                        if (settings.hideCodes) {
                            vm.showToast(context.getString(R.string.hide_codes_blocks_secret))
                        } else {
                            pendingAction = "share"
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !settings.hideCodes && !account.isSteam
                ) {
                    Icon(
                        imageVector = AppIcons.QrCodeScanner,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.share_account),
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { pendingAction = "delete" },
                    enabled = !settings.hideCodes,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = AppIcons.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = stringResource(R.string.delete),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }

        // ---- PIN entry overlay for protected actions ----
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
                        executeAction(pendingAction ?: "")
                        pendingAction = null
                    } else {
                        pinError = context.getString(R.string.pin_wrong)
                        vm.checkSelfDestructPin(pin)
                    }
                },
                onCancel = {
                    pinMode = false
                    pinError = null
                    pendingAction = null
                }
            )
        }

        // ---- verification method chooser ----
        val action = pendingAction
        if (action != null && !pinMode) {
            AlertDialog(
                onDismissRequest = {},
                title = { Text(stringResource(R.string.verify_title)) },
                text = {
                    Column {
                        if (onRequireBiometric != null) {
                            VerifyOption(
                                icon = AppIcons.Fingerprint,
                                label = stringResource(R.string.verify_biometric)
                            ) {
                                pendingAction = null
                                onRequireBiometric { executeAction(action) }
                            }
                        }
                        if (onRequireCredential != null) {
                            VerifyOption(
                                icon = AppIcons.Security,
                                label = stringResource(R.string.verify_credential)
                            ) {
                                pendingAction = null
                                onRequireCredential { executeAction(action) }
                            }
                        }
                        if (hasPin) {
                            VerifyOption(
                                icon = AppIcons.Keyboard,
                                label = stringResource(R.string.verify_pin)
                            ) {
                                pinMode = true
                                pinError = null
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { pendingAction = null }) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            )
        }
    }

    if (showDeleteDialog && account != null) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.delete_title)) },
            text = { Text(stringResource(R.string.delete_message, account.displayTitle)) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    vm.deleteAccount(account)
                    onDeleted()
                }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun VerifyOption(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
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
