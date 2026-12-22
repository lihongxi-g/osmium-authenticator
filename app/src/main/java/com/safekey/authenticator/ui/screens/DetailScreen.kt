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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safekey.authenticator.MainViewModel
import com.safekey.authenticator.R
import com.safekey.authenticator.model.Account
import com.safekey.authenticator.security.ClipboardHelper
import com.safekey.authenticator.ui.components.AccountIcon
import com.safekey.authenticator.ui.components.AppIcons
import com.safekey.authenticator.ui.components.IconButtonCompat
import com.safekey.authenticator.ui.components.IosAlertDialog
import com.safekey.authenticator.ui.components.IosCountdownRing
import com.safekey.authenticator.ui.components.IosDialogAction
import com.safekey.authenticator.ui.components.IosDisclosureChevron
import com.safekey.authenticator.ui.components.IosGroupedCard
import com.safekey.authenticator.ui.components.IosGroupedList
import com.safekey.authenticator.ui.components.IosHairline
import com.safekey.authenticator.ui.components.IosIconBadge
import com.safekey.authenticator.ui.components.IosTintedButton
import com.safekey.authenticator.ui.components.SimpleTopBar
import com.safekey.authenticator.ui.components.rememberCodeReveal
import com.safekey.authenticator.ui.components.scrollBelowTopBar
import com.safekey.authenticator.ui.theme.LocalFontScale
import com.safekey.authenticator.ui.theme.iosPalette
import com.safekey.authenticator.ui.theme.monospaceFamily

/**
 * Account detail. Viewing the raw secret and editing the account are both
 * protected: biometric / system credential / Osmium PIN, any one passes.
 */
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
    val palette = iosPalette
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showSecret by remember { mutableStateOf(false) }
    val codeReveal = rememberCodeReveal()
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
            containerColor = palette.groupedBackground,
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
                                onClick = { if (!locked) pendingAction = "edit" },
                                tint = if (locked) palette.tertiaryLabel else palette.accent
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
                    .padding(vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (settings.showIcons || account.hasIcon) {
                    AccountIcon(
                        account = account,
                        size = 56.dp,
                        fallbackLetter = settings.letterIcons,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }
                Text(
                    text = account.displayTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.label,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
                if (account.displaySubtitle.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = account.displaySubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.secondaryLabel,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
                Spacer(Modifier.height(22.dp))

                // Prominent code card
                IosGroupedCard(cornerRadius = 14.dp) {
                    val codeMasked = settings.hideCodes && !codeReveal.revealed
                    val rawFormatted = when {
                        ui.code.length == 6 && ui.code.all(Char::isDigit) ->
                            "${ui.code.substring(0, 3)} ${ui.code.substring(3)}"
                        ui.code.length == 8 && ui.code.all(Char::isDigit) ->
                            "${ui.code.substring(0, 4)} ${ui.code.substring(4)}"
                        else -> ui.code
                    }
                    val codeText = if (codeMasked) "\u2022\u2022\u2022\u2022\u2022\u2022" else rawFormatted
                    val expiring = !ui.isHotp && ui.remainingSeconds <= 5
                    val warning = !ui.isHotp && ui.remainingSeconds <= 10
                    val codeColor = when {
                        codeMasked -> palette.secondaryLabel
                        expiring -> palette.destructive
                        warning -> palette.orange
                        else -> palette.accent
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                onClickLabel = stringResource(
                                    if (codeMasked) R.string.tap_to_reveal else R.string.copy_code
                                )
                            ) {
                                if (codeMasked) {
                                    codeReveal.show()
                                } else {
                                    ClipboardHelper.copy(context, ui.code)
                                    vm.incrementCopyCount(account.id)
                                    vm.showToast(context.getString(R.string.code_copied))
                                }
                            }
                            .padding(horizontal = 20.dp, vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val fontScale = LocalFontScale.current
                        val chars = codeText.length.coerceAtLeast(1)
                        BoxWithConstraints(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            val emUnits = chars * 0.64f + (chars - 1) * (2.5f / 36f)
                            val fit = with(LocalDensity.current) { (maxWidth / emUnits).toSp() }
                            val base = 36.sp * fontScale.coerceAtMost(1.4f)
                            val size = if (fit.value < base.value) fit else base
                            Text(
                                text = codeText,
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontFamily = monospaceFamily,
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = size,
                                    lineHeight = size * 1.15f,
                                    letterSpacing = 2.sp * fontScale.coerceAtMost(1.3f)
                                ),
                                color = codeColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        if (ui.isHotp) {
                            Text(
                                text = stringResource(R.string.hotp_counter, account.counter),
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                color = palette.secondaryLabel
                            )
                            Spacer(Modifier.height(12.dp))
                            IosTintedButton(
                                text = stringResource(R.string.hotp_next),
                                onClick = { vm.incrementCounter(account.id) }
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IosCountdownRing(
                                    remainingFraction = 1f - ui.periodFraction,
                                    remainingSeconds = ui.remainingSeconds,
                                    size = 18.dp,
                                    strokeWidth = 2.2.dp
                                )
                                Text(
                                    text = stringResource(R.string.seconds_remaining, ui.remainingSeconds),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                    color = when {
                                        expiring -> palette.destructive
                                        warning -> palette.orange
                                        else -> palette.secondaryLabel
                                    }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (codeMasked) AppIcons.Visibility else AppIcons.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = palette.tertiaryLabel
                            )
                            Text(
                                text = stringResource(
                                    if (codeMasked) R.string.tap_to_reveal else R.string.copy_code
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.secondaryLabel
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (account.isHotp)
                        stringResource(R.string.hotp_params, account.algorithm, account.digits)
                    else
                        stringResource(R.string.totp_params, account.algorithm, account.digits, account.period),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryLabel,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )

                Spacer(Modifier.height(22.dp))

                if (showSecret) {
                    IosGroupedCard(
                        backgroundColor = palette.destructiveTint,
                        cornerRadius = 12.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.secret_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.destructive
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = account.secret,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = monospaceFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = palette.label,
                                    maxLines = 4,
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
                                tint = palette.destructive
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }

                // Grouped actions list (iOS Settings / Passwords style)
                IosGroupedList(
                    rows = buildList {
                        if (!showSecret) {
                            add {
                                DetailActionRow(
                                    icon = AppIcons.Visibility,
                                    badgeColor = palette.accent,
                                    label = stringResource(R.string.show_secret),
                                    enabled = !settings.hideCodes,
                                    onClick = {
                                        if (settings.hideCodes) {
                                            vm.showToast(context.getString(R.string.hide_codes_blocks_secret))
                                        } else {
                                            pendingAction = "view"
                                        }
                                    }
                                )
                            }
                        }
                        add {
                            DetailActionRow(
                                icon = AppIcons.QrCodeScanner,
                                badgeColor = palette.indigo,
                                label = stringResource(R.string.share_account),
                                enabled = !settings.hideCodes && !account.isSteam,
                                onClick = {
                                    if (settings.hideCodes) {
                                        vm.showToast(context.getString(R.string.hide_codes_blocks_secret))
                                    } else {
                                        pendingAction = "share"
                                    }
                                }
                            )
                        }
                    }
                )

                Spacer(Modifier.height(20.dp))

                // Classic iOS standalone destructive button cell
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = palette.cardBackground,
                    enabled = !settings.hideCodes,
                    onClick = { pendingAction = "delete" }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.delete),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = if (settings.hideCodes) palette.tertiaryLabel else palette.destructive
                        )
                    }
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
            IosAlertDialog(
                title = stringResource(R.string.verify_title),
                actions = listOf(
                    IosDialogAction(
                        label = stringResource(R.string.cancel),
                        onClick = { pendingAction = null },
                        bold = true
                    )
                )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    var count = 0
                    if (onRequireBiometric != null) {
                        VerifyOption(
                            icon = AppIcons.Fingerprint,
                            label = stringResource(R.string.verify_biometric)
                        ) {
                            pendingAction = null
                            onRequireBiometric { executeAction(action) }
                        }
                        count++
                    }
                    if (onRequireCredential != null) {
                        if (count > 0) IosHairline()
                        VerifyOption(
                            icon = AppIcons.Security,
                            label = stringResource(R.string.verify_credential)
                        ) {
                            pendingAction = null
                            onRequireCredential { executeAction(action) }
                        }
                        count++
                    }
                    if (hasPin) {
                        if (count > 0) IosHairline()
                        VerifyOption(
                            icon = AppIcons.Keyboard,
                            label = stringResource(R.string.verify_pin)
                        ) {
                            pinMode = true
                            pinError = null
                        }
                    }
                }
            }
        }
    }

    if (showDeleteDialog && account != null) {
        IosAlertDialog(
            title = stringResource(R.string.delete_title),
            actions = listOf(
                IosDialogAction(
                    label = stringResource(R.string.cancel),
                    onClick = { showDeleteDialog = false }
                ),
                IosDialogAction(
                    label = stringResource(R.string.delete),
                    destructive = true,
                    bold = true,
                    onClick = {
                        showDeleteDialog = false
                        vm.deleteAccount(account)
                        onDeleted()
                    }
                )
            )
        ) {
            Text(
                text = stringResource(R.string.delete_message, account.displayTitle),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.secondaryLabel,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun DetailActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    badgeColor: androidx.compose.ui.graphics.Color,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val palette = iosPalette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        IosIconBadge(
            icon = icon,
            backgroundColor = if (enabled) badgeColor else palette.tertiaryLabel
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) palette.label else palette.tertiaryLabel,
            modifier = Modifier.weight(1f)
        )
        IosDisclosureChevron()
    }
}

@Composable
private fun VerifyOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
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
