package com.safekey.authenticator.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.safekey.authenticator.AccountUi
import com.safekey.authenticator.R
import com.safekey.authenticator.tags.TagColor
import com.safekey.authenticator.ui.theme.LocalFontScale
import com.safekey.authenticator.ui.theme.iosPalette
import com.safekey.authenticator.ui.theme.monospaceFamily
import kotlinx.coroutines.delay

/** What a hidden code shows instead of its digits. */
private const val HiddenCodeDots = "\u2022\u2022\u2022\u2022\u2022\u2022"

/** How long a revealed code stays readable before the dots come back. */
private const val RevealTimeoutMs = 6_000L

/**
 * Reveal-on-tap state for accounts whose codes are hidden.
 */
@Stable
class CodeReveal internal constructor(private val state: MutableState<Boolean>) {
    val revealed: Boolean get() = state.value
    fun show() { state.value = true }
    fun hide() { state.value = false }
}

@Composable
fun rememberCodeReveal(): CodeReveal {
    val state = remember { mutableStateOf(false) }
    LaunchedEffect(state.value) {
        if (state.value) {
            delay(RevealTimeoutMs)
            state.value = false
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) state.value = false
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return remember { CodeReveal(state) }
}

/**
 * Clean iOS-styled account row card:
 *   Left:  optional icon + issuer title + account subtitle + subtle tag dots
 *   Right: tabular monospace code (with generous gap so titles never touch!) +
 *          circular countdown ring & seconds / HOTP badge
 */
@Composable
fun CodeCard(
    ui: AccountUi,
    onCopyCode: () -> Unit,
    modifier: Modifier = Modifier,
    hideCode: Boolean = false,
    showTags: Boolean = true,
    showIcons: Boolean = false,
    letterIcons: Boolean = true
) {
    val reveal = rememberCodeReveal()
    val masked = hideCode && !reveal.revealed
    val palette = iosPalette

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = palette.cardBackground,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AccountHeader(
                title = ui.account.displayTitle,
                subtitle = ui.account.displaySubtitle,
                uiTags = if (showTags) ui.account.tags else emptyList(),
                showIcon = showIcons,
                letterIcons = letterIcons,
                account = ui.account,
                modifier = Modifier.weight(1f)
            )
            CodeDisplay(
                code = if (masked) HiddenCodeDots else formatDisplayCode(ui.code),
                remainingSeconds = ui.remainingSeconds,
                remainingFraction = 1f - ui.periodFraction,
                isHotp = ui.isHotp,
                masked = masked,
                onTap = {
                    if (masked) reveal.show() else onCopyCode()
                }
            )
        }
    }
}

/** Groups standard 6-digit and 8-digit numeric codes with a narrow hair space feel. */
private fun formatDisplayCode(raw: String): String = when {
    raw.length == 6 && raw.all(Char::isDigit) -> "${raw.substring(0, 3)} ${raw.substring(3)}"
    raw.length == 8 && raw.all(Char::isDigit) -> "${raw.substring(0, 4)} ${raw.substring(4)}"
    else -> raw
}

/** Static per-account identity — skipped by Compose when unchanged. */
@Composable
private fun AccountHeader(
    title: String,
    subtitle: String,
    uiTags: List<com.safekey.authenticator.model.Tag>,
    account: com.safekey.authenticator.model.Account,
    showIcon: Boolean,
    letterIcons: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = iosPalette
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showIcon) {
            AccountIcon(
                account = account,
                size = 38.dp,
                fallbackLetter = letterIcons,
                modifier = Modifier.padding(end = 12.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (uiTags.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 3.dp)
                ) {
                    uiTags.take(2).forEach { tag ->
                        Row(
                            modifier = Modifier.weight(1f, fill = false),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Spacer(
                                Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(TagColor.toComposeColor(tag.color))
                            )
                            Text(
                                text = tag.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.secondaryLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (uiTags.size > 2) {
                        Text(
                            text = "+${uiTags.size - 2}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.tertiaryLabel,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/** Live code + countdown ring — the only part that re-renders each tick. */
@Composable
private fun CodeDisplay(
    code: String,
    remainingSeconds: Int,
    remainingFraction: Float,
    isHotp: Boolean,
    masked: Boolean,
    onTap: () -> Unit
) {
    val palette = iosPalette
    val expiring = !isHotp && remainingSeconds <= 5
    val warning = !isHotp && remainingSeconds <= 10
    val codeColor = when {
        masked -> palette.secondaryLabel
        expiring -> palette.destructive
        warning -> palette.orange
        else -> palette.accent
    }
    val actionLabel = stringResource(if (masked) R.string.tap_to_reveal else R.string.copy_code)
    val fontScale = LocalFontScale.current
    val codeScale = fontScale.coerceAtMost(1.35f)
    val baseSp = if (code.length >= 8) 19f else 21f
    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClickLabel = actionLabel) { onTap() }
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Text(
            text = code,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = monospaceFamily,
                fontFeatureSettings = "tnum",
                fontWeight = FontWeight.SemiBold,
                fontSize = baseSp.sp * codeScale,
                lineHeight = (baseSp + 5f).sp * codeScale,
                letterSpacing = 0.4.sp * codeScale
            ),
            maxLines = 1,
            softWrap = false,
            color = codeColor
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (!isHotp) {
                IosCountdownRing(
                    remainingFraction = remainingFraction,
                    remainingSeconds = remainingSeconds,
                    size = 13.dp,
                    strokeWidth = 1.8.dp
                )
                Text(
                    text = "${remainingSeconds}s",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.Medium
                    ),
                    color = when {
                        expiring -> palette.destructive
                        warning -> palette.orange
                        else -> palette.secondaryLabel
                    },
                    maxLines = 1
                )
            } else {
                Text(
                    text = "HOTP",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = palette.secondaryLabel,
                    maxLines = 1
                )
            }
            if (masked) {
                Icon(
                    imageVector = AppIcons.Visibility,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp),
                    tint = palette.secondaryLabel
                )
            } else {
                Icon(
                    imageVector = AppIcons.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                    tint = palette.tertiaryLabel
                )
            }
        }
    }
}
