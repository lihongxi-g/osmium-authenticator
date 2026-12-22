package com.safekey.authenticator.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.safekey.authenticator.R
import com.safekey.authenticator.ui.components.AppIcons
import com.safekey.authenticator.ui.components.CenteredScrollColumn
import com.safekey.authenticator.ui.theme.iosPalette

private const val PIN_LENGTH = 6

/**
 * Shared numeric pad styled after the iOS Passcode screen.
 */
@Composable
fun PinPadScreen(
    title: String,
    subtitle: String? = null,
    error: String? = null,
    onPinEntered: suspend (String) -> Unit,
    onCancel: (() -> Unit)? = null,
    cancelLabel: String? = null,
    modifier: Modifier = Modifier
) {
    val palette = iosPalette
    var pin by remember { mutableStateOf("") }
    var verifying by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    CenteredScrollColumn(
        modifier = modifier.background(palette.groupedBackground),
        contentPadding = PaddingValues(horizontal = 32.dp, vertical = 24.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp
            ),
            color = palette.label,
            textAlign = TextAlign.Center
        )
        if (subtitle != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.secondaryLabel,
                textAlign = TextAlign.Center
            )
        }
        Spacer(Modifier.height(28.dp))

        // Crisp iOS passcode dot rings
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            repeat(PIN_LENGTH) { index ->
                val filled = index < pin.length
                Box(
                    modifier = Modifier
                        .size(13.dp)
                        .clip(CircleShape)
                        .background(if (filled) palette.label else Color.Transparent)
                        .border(
                            width = 1.25.dp,
                            color = if (filled) palette.label else palette.tertiaryLabel,
                            shape = CircleShape
                        )
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        if (error != null) {
            Text(
                text = error,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.destructive,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
        } else {
            Spacer(Modifier.height(28.dp))
        }

        // Number pad 3x4 (iOS circular key rhythm)
        val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", "del")
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            keys.chunked(3).forEach { rowKeys ->
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    rowKeys.forEach { key ->
                        when (key) {
                            "" -> Spacer(Modifier.size(74.dp))
                            "del" -> PinKey(
                                label = "",
                                icon = true,
                                onClick = { if (!verifying) pin = pin.dropLast(1) }
                            )
                            else -> PinKey(
                                label = key,
                                icon = false,
                                onClick = {
                                    if (!verifying && pin.length < PIN_LENGTH) {
                                        pin += key
                                        if (pin.length == PIN_LENGTH) {
                                            val entered = pin
                                            pin = ""
                                            verifying = true
                                            scope.launch {
                                                try {
                                                    onPinEntered(entered)
                                                } finally {
                                                    verifying = false
                                                }
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        if (onCancel != null) {
            Spacer(Modifier.height(24.dp))
            Text(
                text = cancelLabel ?: stringResource(R.string.cancel),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = palette.accent,
                modifier = Modifier
                    .clickable(enabled = !verifying) { onCancel() }
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun PinKey(label: String, icon: Boolean, onClick: () -> Unit) {
    val palette = iosPalette
    if (icon) {
        Surface(
            modifier = Modifier.size(74.dp),
            shape = CircleShape,
            color = Color.Transparent,
            onClick = onClick
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = AppIcons.Backspace,
                    contentDescription = stringResource(R.string.pin_delete),
                    modifier = Modifier.size(26.dp),
                    tint = palette.label
                )
            }
        }
    } else {
        Surface(
            modifier = Modifier.size(74.dp),
            shape = CircleShape,
            color = if (palette.isDark) palette.elevatedBackground else palette.cardBackground,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            onClick = onClick
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 30.sp,
                        lineHeight = 34.sp,
                        fontWeight = FontWeight.Normal,
                        fontFeatureSettings = "tnum"
                    ),
                    color = palette.label
                )
            }
        }
    }
}

/** Full-screen PIN verification gate — opaque background covering content beneath. */
@Composable
fun PinVerifyScreen(
    title: String,
    subtitle: String?,
    error: String?,
    remainingAttempts: Int?,
    onVerify: suspend (String) -> Unit,
    onCancel: (() -> Unit)? = null,
    cancelLabel: String? = null
) {
    val palette = iosPalette
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.groupedBackground),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PinPadScreen(
            title = title,
            subtitle = subtitle,
            error = error,
            onPinEntered = onVerify,
            onCancel = onCancel,
            cancelLabel = cancelLabel,
            modifier = Modifier.weight(1f)
        )
        if (remainingAttempts != null) {
            Text(
                text = stringResource(R.string.pin_attempts_left, remainingAttempts),
                style = MaterialTheme.typography.labelSmall,
                color = palette.destructive,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(top = 4.dp, bottom = 16.dp)
            )
        }
    }
}

/** Two-step PIN setup: enter twice, with an optional validator. */
@Composable
fun PinSetupScreen(
    title: String,
    description: String,
    onDone: suspend (String) -> Unit,
    onCancel: () -> Unit,
    onValidate: (suspend (String) -> Boolean)? = null,
    validateError: String? = null,
    cancelLabel: String? = null
) {
    var step by remember { mutableStateOf(0) }
    var firstPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val mismatchText = stringResource(R.string.pin_mismatch)
    val confirmTitle = stringResource(R.string.pin_confirm_title)

    if (step == 0) {
        PinPadScreen(
            title = title,
            subtitle = description,
            error = error,
            onPinEntered = { pin ->
                firstPin = pin
                step = 1
                error = null
            },
            onCancel = onCancel,
            cancelLabel = cancelLabel
        )
    } else {
        PinPadScreen(
            title = confirmTitle,
            subtitle = null,
            error = error,
            onPinEntered = { pin ->
                if (pin == firstPin) {
                    if (onValidate == null || onValidate(pin)) {
                        onDone(pin)
                    } else {
                        error = validateError ?: mismatchText
                        step = 0
                        firstPin = ""
                    }
                } else {
                    error = mismatchText
                    step = 0
                    firstPin = ""
                }
            },
            onCancel = onCancel,
            cancelLabel = cancelLabel
        )
    }
}
