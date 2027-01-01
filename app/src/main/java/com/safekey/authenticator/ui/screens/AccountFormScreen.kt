package com.safekey.authenticator.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.safekey.authenticator.ui.components.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.safekey.authenticator.MainViewModel
import com.safekey.authenticator.R
import com.safekey.authenticator.model.Account
import com.safekey.authenticator.model.Tag
import com.safekey.authenticator.totp.Base32
import com.safekey.authenticator.totp.OtpUriParser
import com.safekey.authenticator.totp.ParsedOtpUri
import com.safekey.authenticator.ui.components.AccountIcon
import com.safekey.authenticator.ui.components.SimpleTopBar
import com.safekey.authenticator.ui.components.scrollBelowTopBar
import com.safekey.authenticator.ui.navigation.Screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountFormScreen(
    vm: MainViewModel,
    accountId: String?,
    prefillUri: ParsedOtpUri?,
    onDone: () -> Unit,
    onBack: () -> Unit
) {
    val existing by vm.accounts.collectAsState()
    val availableTags by vm.tags.collectAsState()
    val settings by vm.settings.collectAsState()
    val context = LocalContext.current
    val editing = accountId != null
    val editingAccount = existing.firstOrNull { it.id == accountId }

    // The draft is saveable on purpose: the lock gate (and the language
    // recreate) disposes this screen, and a half-filled manual-add form used to
    // come back completely blank — e.g. after switching to the browser for the
    // setup key. SaveableStateHolder in MainActivity keeps it alive.
    var issuer by rememberSaveable { mutableStateOf("") }
    var label by rememberSaveable { mutableStateOf("") }
    var secret by rememberSaveable { mutableStateOf("") }
    var algorithm by rememberSaveable { mutableStateOf(Account.ALGO_SHA1) }
    var digits by rememberSaveable { mutableStateOf(6) }
    var period by rememberSaveable { mutableStateOf("30") }
    var type by rememberSaveable { mutableStateOf(Account.TYPE_TOTP) }
    // HOTP starting counter, kept as text so the field can be cleared
    // (empty ⇒ 0). Digits-only, capped at 15 chars (Long.MAX is 19 digits).
    var counterText by rememberSaveable { mutableStateOf("0") }
    var selectedTagIds by rememberSaveable(
        stateSaver = Saver<Set<String>, String>(
            restore = { value -> value.split(",").filter { it.isNotEmpty() }.toSet() },
            save = { value -> value.joinToString(",") }
        )
    ) { mutableStateOf(emptySet()) }
    var error by remember { mutableStateOf<String?>(null) }
    var initialized by rememberSaveable { mutableStateOf(false) }

    // Initialize from the account being edited — only once per screen instance,
    // otherwise a restored draft would be overwritten by the stored values.
    LaunchedEffect(accountId) {
        if (initialized) return@LaunchedEffect
        if (accountId != null) {
            val account = existing.firstOrNull { it.id == accountId }
            if (account != null) {
                issuer = account.issuer
                label = account.label
                secret = account.secret
                algorithm = account.algorithm
                digits = account.digits
                period = account.period.toString()
                type = account.type
                counterText = account.counter.toString()
                selectedTagIds = account.tags.map { it.id }.toSet()
            }
        } else if (prefillUri != null) {
            issuer = prefillUri.issuer
            label = prefillUri.label
            secret = prefillUri.secret
            algorithm = prefillUri.algorithm
            digits = prefillUri.digits
            period = prefillUri.period.toString()
            type = prefillUri.type
            counterText = prefillUri.counter.toString()
        }
        initialized = true
    }

    // Paste mode: try to parse the clipboard as otpauth:// on first open
    if (prefillUri == null && accountId == null && !initialized) {
        // nothing — wait for the LaunchedEffect above
    }

    Scaffold(
        topBar = {
            SimpleTopBar(
                title = stringResource(if (editing) R.string.edit else R.string.add_account),
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scrollBelowTopBar(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = issuer,
                onValueChange = { issuer = it },
                label = { Text(stringResource(R.string.issuer_label)) },
                placeholder = { Text("Google") },
                singleLine = true,
                isError = error != null && issuer.isBlank(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text(stringResource(R.string.account_name_label)) },
                placeholder = { Text("example@gmail.com") },
                singleLine = true,
                isError = error != null && label.isBlank(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = secret,
                onValueChange = { secret = it.uppercase() },
                textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr),
                label = { Text(stringResource(R.string.secret_label)) },
                placeholder = { Text("JBSWY3DPEHPK3PXP") },
                singleLine = true,
                isError = error != null && !Base32.isValid(secret),
                modifier = Modifier.fillMaxWidth()
            )
            if (error != null) {
                Text(
                    text = error ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (editingAccount != null) {
                Text(
                    text = stringResource(R.string.icon_row_title),
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable {
                            vm.nav.push(
                                Screen.IconPicker(editingAccount.id, editingAccount.issuer)
                            )
                        }
                        .padding(vertical = 8.dp)
                ) {
                    if (editingAccount.hasIcon) {
                        AccountIcon(
                            account = editingAccount,
                            size = 40.dp,
                            modifier = Modifier.padding(end = 12.dp)
                        )
                    }
                    Text(
                        text = stringResource(
                            if (editingAccount.hasIcon) R.string.icon_row_change
                            else R.string.icon_row_none
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(
                text = stringResource(R.string.account_type_label),
                style = MaterialTheme.typography.labelLarge
            )
            Row {
                FilterChip(
                    selected = type == Account.TYPE_TOTP,
                    onClick = { type = Account.TYPE_TOTP },
                    label = { Text(stringResource(R.string.account_type_totp)) },
                    modifier = Modifier.padding(end = 8.dp)
                )
                FilterChip(
                    selected = type == Account.TYPE_HOTP,
                    onClick = { type = Account.TYPE_HOTP },
                    label = { Text(stringResource(R.string.account_type_hotp)) }
                )
            }

            if (type == Account.TYPE_HOTP) {
                OutlinedTextField(
                    value = counterText,
                    onValueChange = { counterText = it.filter(Char::isDigit).take(15) },
                    label = { Text(stringResource(R.string.hotp_counter_label)) },
                    supportingText = { Text(stringResource(R.string.hotp_counter_hint)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Text(
                text = stringResource(R.string.algorithm_label),
                style = MaterialTheme.typography.labelLarge
            )
            Text(
                text = stringResource(R.string.algorithm_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Account.SUPPORTED_ALGORITHMS.forEach { algo ->
                    FilterChip(
                        selected = algorithm == algo,
                        onClick = { algorithm = algo },
                        label = { Text(algo) }
                    )
                }
            }

            Text(
                text = stringResource(R.string.digits_label),
                style = MaterialTheme.typography.labelLarge
            )
            if (editingAccount?.isSteam == true) {
                // Steam Guard is always 5 chars — the digits picker doesn't apply
                Text(
                    text = "5 (Steam Guard)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Account.SUPPORTED_DIGITS.forEach { d ->
                        FilterChip(
                            selected = digits == d,
                            onClick = { digits = d },
                            label = { Text("$d") }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = period,
                onValueChange = { period = it.filter { c -> c.isDigit() }.take(3) },
                label = { Text(stringResource(R.string.period_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                isError = error != null && (period.toIntOrNull() ?: 0) !in 1..600,
                modifier = Modifier.fillMaxWidth()
            )

            if (settings.tagsEnabled && availableTags.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.tag_name),
                    style = MaterialTheme.typography.labelLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    availableTags.forEach { tag ->
                        FilterChip(
                            selected = tag.id in selectedTagIds,
                            onClick = { selectedTagIds = selectedTagIds.toMutableSet().also { if (!it.add(tag.id)) it.remove(tag.id) } },
                            label = { Text(tag.name) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            Button(
                onClick = {
                    val errorId = validate(issuer, label, secret, period)
                    if (errorId == null) {
                        val p = period.toInt()
                        // Empty counter field = 0; the field only accepts
                        // digits so a parse failure is impossible after the
                        // 15-char cap (Long.MAX is 19 digits).
                        val hotpCounter = counterText.toLongOrNull() ?: 0L
                        if (editing && accountId != null) {
                            vm.updateAccount(
                                accountId, issuer, label, secret, algorithm, digits, p,
                                selectedTagIds,
                                if (type == Account.TYPE_HOTP) hotpCounter else null
                            )
                        } else {
                            vm.addAccount(
                                issuer, label, secret, algorithm, digits, p,
                                type, if (type == Account.TYPE_HOTP) hotpCounter else 0L,
                                selectedTagIds
                            )
                        }
                        onDone()
                    } else {
                        error = context.getString(errorId)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.save))
            }
        }
    }
}

private fun validate(issuer: String, label: String, secret: String, period: String): Int? {
    return when {
        !Base32.isValid(secret) -> R.string.error_secret_invalid
        else -> {
            val bytes = try { Base32.decode(secret) } catch (_: Exception) { ByteArray(0) }
            val p = period.toIntOrNull() ?: 0
            when {
                bytes.size in 1..9 -> R.string.error_secret_too_short
                p !in 1..600 -> R.string.error_period_invalid
                else -> null
            }
        }
    }
}
