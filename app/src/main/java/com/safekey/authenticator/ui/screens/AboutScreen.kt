package com.safekey.authenticator.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safekey.authenticator.BuildConfig
import com.safekey.authenticator.MainViewModel
import com.safekey.authenticator.R
import com.safekey.authenticator.legal.LegalDoc
import com.safekey.authenticator.legal.LegalDocState
import com.safekey.authenticator.legal.LegalDocsRepository
import com.safekey.authenticator.legal.LegalLang
import com.safekey.authenticator.security.AppLog
import com.safekey.authenticator.security.ClipboardHelper
import com.safekey.authenticator.ui.components.AppIcons
import com.safekey.authenticator.ui.components.IosAlertDialog
import com.safekey.authenticator.ui.components.IosDialogAction
import com.safekey.authenticator.ui.components.IosDisclosureChevron
import com.safekey.authenticator.ui.components.IosGroupedList
import com.safekey.authenticator.ui.components.IosHairline
import com.safekey.authenticator.ui.components.IosIconBadge
import com.safekey.authenticator.ui.components.SectionHeader
import com.safekey.authenticator.ui.components.SimpleTopBar
import com.safekey.authenticator.ui.components.UpdateAvailableDialog
import com.safekey.authenticator.ui.components.scrollBelowTopBar
import com.safekey.authenticator.ui.dev.DevStrings
import com.safekey.authenticator.ui.navigation.Screen
import com.safekey.authenticator.ui.theme.iosPalette
import com.safekey.authenticator.update.UpdateChecker
import com.safekey.authenticator.update.UpdateInfo
import com.safekey.authenticator.update.UpdateResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AboutScreen(
    vm: MainViewModel,
    onBack: () -> Unit,
    onRequireBiometric: ((onSuccess: () -> Unit) -> Unit)? = null,
    onRequireCredential: ((onSuccess: () -> Unit) -> Unit)? = null
) {
    val context = LocalContext.current
    val palette = iosPalette
    var showTerms by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    var updateChecking by remember { mutableStateOf(false) }
    var updateFound by remember { mutableStateOf<UpdateInfo?>(null) }
    val legalStates by LegalDocsRepository.states.collectAsState()
    val scope = rememberCoroutineScope()
    val dev = DevStrings.forContext(context)
    val haptics = LocalHapticFeedback.current

    // Hidden entry: seven taps on the app name unlock developer mode.
    var devTapCount by remember { mutableStateOf(0) }
    var showDevAuthDialog by remember { mutableStateOf(false) }
    var showDevPinEntry by remember { mutableStateOf(false) }
    var devPinError by remember { mutableStateOf<String?>(null) }

    fun enableDeveloperMode() {
        vm.setDevModeEnabled(true)
        vm.showToast(dev.devEnabled)
    }

    Scaffold(
        containerColor = palette.groupedBackground,
        topBar = { SimpleTopBar(title = stringResource(R.string.settings_about), onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scrollBelowTopBar(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(palette.accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Security,
                    contentDescription = null,
                    modifier = Modifier.size(34.dp),
                    tint = Color.White
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Osmium",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp
                ),
                color = palette.label,
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    devTapCount++
                    if (devTapCount >= 3) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    if (devTapCount >= 7) {
                        devTapCount = 0
                        showDevAuthDialog = true
                    }
                }
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodySmall,
                color = palette.secondaryLabel
            )
            Spacer(Modifier.height(24.dp))

            IosGroupedList(
                rows = listOf(
                    {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !updateChecking) {
                                    updateChecking = true
                                    scope.launch {
                                        val includePreview = vm.settings.value.checkPreviewUpdates
                                        val result = withContext(Dispatchers.IO) {
                                            UpdateChecker.check(
                                                includeStable = true,
                                                includePreview = includePreview
                                            )
                                        }
                                        updateChecking = false
                                        when (result) {
                                            is UpdateResult.Found -> updateFound = result.info
                                            UpdateResult.UpToDate -> vm.showToast(
                                                context.getString(
                                                    R.string.update_up_to_date, BuildConfig.VERSION_NAME
                                                )
                                            )
                                            UpdateResult.Failed ->
                                                vm.showToast(context.getString(R.string.update_check_failed))
                                        }
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            IosIconBadge(icon = AppIcons.Refresh, backgroundColor = palette.green)
                            Text(
                                text = stringResource(R.string.check_updates),
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.label,
                                modifier = Modifier.weight(1f)
                            )
                            if (updateChecking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = palette.secondaryLabel
                                )
                            } else {
                                IosDisclosureChevron()
                            }
                        }
                    },
                    { AboutLinkRow(AppIcons.MenuBook, palette.gray, stringResource(R.string.about_terms_title)) { showTerms = true } },
                    { AboutLinkRow(AppIcons.Security, palette.accent, stringResource(R.string.about_privacy_title)) { showPrivacy = true } },
                    { AboutLinkRow(AppIcons.Info, palette.indigo, stringResource(R.string.attributions_title)) { vm.nav.push(Screen.Attributions) } },
                    { AboutLinkRow(AppIcons.Palette, palette.pink, stringResource(R.string.donation_entry_title)) { vm.nav.push(Screen.Donation) } }
                )
            )

            Box(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(stringResource(R.string.about_follow), topSpacing = 24.dp)
            }
            IosGroupedList(
                separatorStartInset = 60.dp,
                rows = listOf(
                    { AboutLinkRow(AppIcons.Telegram, palette.teal, stringResource(R.string.social_telegram)) { openUrl(context, "https://t.me/osmium2fa", vm) } },
                    { AboutLinkRow(AppIcons.GitHub, palette.gray, stringResource(R.string.social_github)) { openUrl(context, "https://github.com/lihongxi-g/osmium-authenticator", vm) } },
                    { AboutLinkRow(AppIcons.Mail, palette.accent, stringResource(R.string.social_mail)) { sendFeedbackEmail(context, vm) } },
                    { AboutLinkRow(AppIcons.Globe, palette.indigo, stringResource(R.string.social_website)) { openUrl(context, "https://osmium.im", vm) } },
                    { AboutLinkRow(AppIcons.FDroid, palette.green, stringResource(R.string.social_fdroid)) { openUrl(context, "https://f-droid.org/packages/com.safekey.authenticator", vm) } }
                )
            )

            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.about_desc),
                style = MaterialTheme.typography.bodySmall,
                color = palette.secondaryLabel,
                textAlign = TextAlign.Start,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            )
            Spacer(Modifier.height(32.dp))
        }
    }

    if (showTerms) {
        LaunchedEffect(Unit) {
            LegalDocsRepository.refreshIfDue(context.applicationContext)
        }
        LegalDialog(
            title = stringResource(R.string.about_terms_title),
            state = legalStates[LegalDoc.TERMS] ?: LegalDocState.Loading,
            onOpenWebsite = {
                openUrl(
                    context,
                    LegalDocsRepository.pageUrl(LegalDoc.TERMS, LegalLang.currentSiteCode(context)),
                    vm
                )
            },
            onRetry = { scope.launch { LegalDocsRepository.refreshNow(context.applicationContext) } },
            onDismiss = { showTerms = false }
        )
    }
    if (showPrivacy) {
        LaunchedEffect(Unit) {
            LegalDocsRepository.refreshIfDue(context.applicationContext)
        }
        LegalDialog(
            title = stringResource(R.string.about_privacy_title),
            state = legalStates[LegalDoc.PRIVACY] ?: LegalDocState.Loading,
            onOpenWebsite = {
                openUrl(
                    context,
                    LegalDocsRepository.pageUrl(LegalDoc.PRIVACY, LegalLang.currentSiteCode(context)),
                    vm
                )
            },
            onRetry = { scope.launch { LegalDocsRepository.refreshNow(context.applicationContext) } },
            onDismiss = { showPrivacy = false }
        )
    }

    if (showDevAuthDialog) {
        IosAlertDialog(
            title = dev.verifyTitle,
            actions = listOf(
                IosDialogAction(
                    label = dev.cancel,
                    bold = true,
                    onClick = { showDevAuthDialog = false }
                )
            )
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                var count = 0
                if (onRequireBiometric != null) {
                    DevVerifyOptionRow(AppIcons.Fingerprint, stringResource(R.string.verify_biometric)) {
                        showDevAuthDialog = false
                        onRequireBiometric { enableDeveloperMode() }
                    }
                    count++
                }
                if (onRequireCredential != null) {
                    if (count > 0) IosHairline()
                    DevVerifyOptionRow(AppIcons.Security, stringResource(R.string.verify_credential)) {
                        showDevAuthDialog = false
                        onRequireCredential { enableDeveloperMode() }
                    }
                    count++
                }
                if (vm.hasLocalPin()) {
                    if (count > 0) IosHairline()
                    DevVerifyOptionRow(AppIcons.Keyboard, stringResource(R.string.verify_pin)) {
                        showDevAuthDialog = false
                        devPinError = null
                        showDevPinEntry = true
                    }
                }
            }
        }
    }

    if (showDevPinEntry) {
        PinVerifyScreen(
            title = stringResource(R.string.pin_verify_title),
            subtitle = stringResource(R.string.pin_verify_subtitle),
            error = devPinError,
            remainingAttempts = vm.remainingAttempts(),
            onVerify = { pin ->
                if (vm.onPinEntered(pin)) {
                    showDevPinEntry = false
                    devPinError = null
                    enableDeveloperMode()
                } else {
                    devPinError = context.getString(R.string.pin_wrong)
                    vm.checkSelfDestructPin(pin)
                }
            },
            onCancel = {
                showDevPinEntry = false
                devPinError = null
            }
        )
    }

    updateFound?.let { info ->
        UpdateAvailableDialog(
            tag = info.tag,
            notes = info.notes,
            url = info.url,
            onOpenReleasePage = { url ->
                updateFound = null
                openUrl(context, url, vm)
            },
            onDismiss = { updateFound = null }
        )
    }
}

@Composable
private fun DevVerifyOptionRow(icon: ImageVector, label: String, onClick: () -> Unit) {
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

/** Grouped row with squircle badge and right-pointing disclosure chevron. */
@Composable
private fun AboutLinkRow(
    icon: ImageVector,
    badgeColor: Color,
    label: String,
    onClick: () -> Unit
) {
    val palette = iosPalette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        IosIconBadge(icon = icon, backgroundColor = badgeColor)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = palette.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        IosDisclosureChevron()
    }
}

@Composable
private fun LegalDialog(
    title: String,
    state: LegalDocState,
    onOpenWebsite: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = iosPalette
    val failed = state is LegalDocState.Failed
    val actions = if (failed) {
        listOf(
            IosDialogAction(stringResource(R.string.legal_retry), onClick = onRetry),
            IosDialogAction(stringResource(R.string.legal_open_website), onClick = onOpenWebsite),
            IosDialogAction(stringResource(R.string.close), bold = true, onClick = onDismiss)
        )
    } else {
        listOf(IosDialogAction(stringResource(R.string.close), bold = true, onClick = onDismiss))
    }

    IosAlertDialog(
        title = title,
        actions = actions
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (state) {
                LegalDocState.Loading -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = palette.secondaryLabel
                        )
                        Spacer(Modifier.size(10.dp))
                        Text(
                            text = stringResource(R.string.legal_loading),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryLabel
                        )
                    }
                }
                is LegalDocState.Loaded -> {
                    Text(
                        text = state.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryLabel,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                LegalDocState.Failed -> {
                    Text(
                        text = stringResource(R.string.legal_fetch_failed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.destructive,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.legal_fetch_failed_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryLabel,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

private fun openUrl(context: android.content.Context, url: String, vm: MainViewModel) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        vm.showToast(context.getString(R.string.no_browser))
    }
}

private fun sendFeedbackEmail(context: android.content.Context, vm: MainViewModel) {
    val log = AppLog.exportText()
    val tail = log.lines().takeLast(40).joinToString("\n")
    val subject = Uri.encode("Osmium v${BuildConfig.VERSION_NAME} Feedback")
    val body = Uri.encode(tail)
    val uri = "mailto:zhif0776@hotmail.com?subject=$subject&body=$body"
    try {
        context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse(uri)))
        ClipboardHelper.copy(context, log)
        vm.showToast(context.getString(R.string.email_log_copied))
    } catch (_: Exception) {
        vm.showToast(context.getString(R.string.no_email_app))
    }
}
