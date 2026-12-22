package com.safekey.authenticator.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.safekey.authenticator.MainViewModel
import com.safekey.authenticator.R
import com.safekey.authenticator.model.Account
import com.safekey.authenticator.totp.Base32
import com.safekey.authenticator.totp.ParsedOtpUri
import com.safekey.authenticator.ui.components.AccountIcon
import com.safekey.authenticator.ui.components.IosDisclosureChevron
import com.safekey.authenticator.ui.components.IosGroupedCard
import com.safekey.authenticator.ui.components.IosHairline
import com.safekey.authenticator.ui.components.IosPrimaryButton
import com.safekey.authenticator.ui.components.IosSegmentedControl
import com.safekey.authenticator.ui.components.IosTagPill
import com.safekey.authenticator.ui.components.IosTextField
import com.safekey.authenticator.ui.components.SectionHeader
import com.safekey.authenticator.ui.components.SimpleTopBar
import com.safekey.authenticator.ui.components.scrollBelowTopBar
import com.safekey.authenticator.ui.navigation.Screen
import com.safekey.authenticator.ui.theme.iosPalette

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
    val palette = iosPalette
    val editing = accountId != null
    val editingAccount = existing.firstOrNull { it.id == accountId }

    var issuer by rememberSaveable { mutableStateOf("") }
    var label by rememberSaveable { mutableStateOf("") }
    var secret by rememberSaveable { mutableStateOf("") }
    var algorithm by rememberSaveable { mutableStateOf(Account.ALGO_SHA1) }
    var digits by rememberSaveable { mutableStateOf(6) }
    var period by rememberSaveable { mutableStateOf("30") }
    var type by rememberSaveable { mutableStateOf(Account.TYPE_TOTP) }
    var counterText by rememberSaveable { mutableStateOf("0") }
    var selectedTagIds by rememberSaveable(
        stateSaver = Saver<Set<String>, String>(
            restore = { value -> value.split(",").filter { it.isNotEmpty() }.toSet() },
            save = { value -> value.joinToString(",") }
        )
    ) { mutableStateOf(emptySet()) }
    var error by remember { mutableStateOf<String?>(null) }
    var initialized by rememberSaveable { mutableStateOf(false) }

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

    Scaffold(
        containerColor = palette.groupedBackground,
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
        ) {
            Spacer(Modifier.height(12.dp))
            IosGroupedCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FormFieldLabel(stringResource(R.string.issuer_label))
                    IosTextField(
                        value = issuer,
                        onValueChange = { issuer = it },
                        placeholder = "Google",
                        isError = error != null && issuer.isBlank()
                    )
                    FormFieldLabel(stringResource(R.string.account_name_label))
                    IosTextField(
                        value = label,
                        onValueChange = { label = it },
                        placeholder = "example@gmail.com",
                        isError = error != null && label.isBlank()
                    )
                    FormFieldLabel(stringResource(R.string.secret_label))
                    IosTextField(
                        value = secret,
                        onValueChange = { secret = it.uppercase() },
                        placeholder = "JBSWY3DPEHPK3PXP",
                        isError = error != null && !Base32.isValid(secret)
                    )
                    if (error != null) {
                        Text(
                            text = error ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.destructive
                        )
                    }
                }
            }

            if (editingAccount != null) {
                SectionHeader(stringResource(R.string.icon_row_title))
                IosGroupedCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                vm.nav.push(
                                    Screen.IconPicker(editingAccount.id, editingAccount.issuer)
                                )
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        if (editingAccount.hasIcon) {
                            AccountIcon(
                                account = editingAccount,
                                size = 38.dp,
                                modifier = Modifier.padding(end = 12.dp)
                            )
                        }
                        Text(
                            text = stringResource(
                                if (editingAccount.hasIcon) R.string.icon_row_change
                                else R.string.icon_row_none
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.accent,
                            modifier = Modifier.weight(1f)
                        )
                        IosDisclosureChevron()
                    }
                }
            }

            SectionHeader(stringResource(R.string.account_type_label))
            IosGroupedCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IosSegmentedControl(
                        options = listOf(
                            Account.TYPE_TOTP to stringResource(R.string.account_type_totp),
                            Account.TYPE_HOTP to stringResource(R.string.account_type_hotp)
                        ),
                        selected = type,
                        onSelect = { type = it }
                    )

                    if (type == Account.TYPE_HOTP) {
                        FormFieldLabel(stringResource(R.string.hotp_counter_label))
                        IosTextField(
                            value = counterText,
                            onValueChange = { counterText = it.filter(Char::isDigit).take(15) },
                            placeholder = "0",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        Text(
                            text = stringResource(R.string.hotp_counter_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.secondaryLabel
                        )
                    }

                    IosHairline()
                    FormFieldLabel(stringResource(R.string.algorithm_label))
                    Text(
                        text = stringResource(R.string.algorithm_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondaryLabel
                    )
                    IosSegmentedControl(
                        options = Account.SUPPORTED_ALGORITHMS.map { it to it },
                        selected = algorithm,
                        onSelect = { algorithm = it }
                    )

                    IosHairline()
                    FormFieldLabel(stringResource(R.string.digits_label))
                    if (editingAccount?.isSteam == true) {
                        Text(
                            text = "5 (Steam Guard)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.secondaryLabel
                        )
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            Account.SUPPORTED_DIGITS.forEach { d ->
                                IosTagPill(
                                    label = "$d",
                                    selected = digits == d,
                                    onClick = { digits = d }
                                )
                            }
                        }
                    }

                    IosHairline()
                    FormFieldLabel(stringResource(R.string.period_label))
                    IosTextField(
                        value = period,
                        onValueChange = { period = it.filter { c -> c.isDigit() }.take(3) },
                        placeholder = "30",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = error != null && (period.toIntOrNull() ?: 0) !in 1..600
                    )
                }
            }

            if (settings.tagsEnabled && availableTags.isNotEmpty()) {
                SectionHeader(stringResource(R.string.tag_name))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    availableTags.forEach { tag ->
                        IosTagPill(
                            label = tag.name,
                            selected = tag.id in selectedTagIds,
                            dotColor = com.safekey.authenticator.tags.TagColor.toComposeColor(tag.color),
                            onClick = {
                                selectedTagIds = selectedTagIds.toMutableSet().also {
                                    if (!it.add(tag.id)) it.remove(tag.id)
                                }
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            IosPrimaryButton(
                text = stringResource(R.string.save),
                onClick = {
                    val errorId = validate(issuer, label, secret, period)
                    if (errorId == null) {
                        val p = period.toInt()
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
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun FormFieldLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
        color = iosPalette.secondaryLabel
    )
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
