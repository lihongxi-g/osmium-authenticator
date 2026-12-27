package com.safekey.authenticator.ui.theme

import android.os.Build
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.safekey.authenticator.data.AppSettings

/**
 * M3 shape scale. Standard tokens stay at their Material defaults (cards were
 * never asked to change); only dialogs — the "popup cards" — use the smaller
 * medium 12dp corner instead of M3's 28dp extraLarge.
 */
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(12.dp)
)

// Fallback palette (no Dynamic Color support, i.e. Android < 12):
// Osmium blue-grey primary family on standard white / near-black backgrounds.
private val FallbackLight = lightColorScheme(
    primary = Color(0xFF4E6075),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD3E1F0),
    onPrimaryContainer = Color(0xFF0C1F32)
)
private val FallbackDark = darkColorScheme(
    primary = Color(0xFFB2C7DB),
    onPrimary = Color(0xFF1A2E42),
    primaryContainer = Color(0xFF34495E),
    onPrimaryContainer = Color(0xFFD3E1F0)
)

/**
 * Whether every screen's top bar draws the blurred page backdrop behind it.
 * Defaults to on; the Appearance page owns the switch.
 */
val LocalTopBarBlur = staticCompositionLocalOf { true }

/**
 * Theme strategy (user decision): Dynamic Color from the wallpaper when
 * available (Android 12+); otherwise the blue-grey Osmium scheme.
 * No custom background colors.
 */
@Composable
fun SafeKeyTheme(
    themeMode: String,
    dynamicColor: Boolean,
    fontScaleEnabled: Boolean = false,
    fontScalePercent: Int = AppSettings.FONT_SCALE_PERCENT_DEFAULT,
    fontFamily: String = AppSettings.FONT_FAMILY_SYSTEM,
    fontWeightBody: Int = AppSettings.FONT_WEIGHT_BODY_DEFAULT,
    hapticEnabled: Boolean = true,
    hapticIntensityPercent: Int = AppSettings.HAPTIC_INTENSITY_DEFAULT,
    topBarBlur: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val darkTheme = when (themeMode) {
        AppSettings.THEME_LIGHT -> false
        AppSettings.THEME_DARK -> true
        else -> isSystemInDarkTheme()
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> FallbackDark
        else -> FallbackLight
    }

    // App text step, saturated against the system scale. The PIN keypad is a
    // fixed 72dp circle and its three-column grid cannot grow sideways, so the
    // text has to stop at a combined 2.0 instead of clipping.
    val systemFontScale = LocalDensity.current.fontScale
    val fontScale = remember(fontScaleEnabled, fontScalePercent, systemFontScale) {
        AppSettings.effectiveFontScale(fontScaleEnabled, fontScalePercent, systemFontScale)
    }
    val typeface = remember(fontFamily) { interfaceFontFamily(fontFamily) }
    // The slider moves the type tokens, not a font axis: the bundled faces ship
    // fixed weight files, so the change always lands on real glyphs.
    val weightDelta = remember(fontFamily, fontWeightBody) {
        AppSettings.fontWeightDelta(fontWeightBody, fontFamily)
    }
    val typography = remember(fontScale, typeface, weightDelta) {
        AppTypography.scaledTo(fontScale).withFamily(typeface).withWeightDelta(weightDelta)
    }
    val hapticTick = rememberHapticTick(hapticEnabled, hapticIntensityPercent)
    val latestTick = rememberUpdatedState(hapticTick)

    CompositionLocalProvider(
        LocalFontScale provides fontScale,
        LocalTopBarBlur provides topBarBlur
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = AppShapes,
            typography = typography
        ) {
            // Clickable surfaces get the tick through the indication, so only
            // real controls vibrate (buttons, switches, rows, the keypad,
            // dialog actions) while the ripple keeps drawing exactly as before.
            val base = ripple()
            val indication = remember(base, latestTick) {
                HapticIndication({ latestTick.value() }, base)
            }
            CompositionLocalProvider(LocalIndication provides indication) {
                content()
            }
        }
    }
}

// Fixed "yes, this is granted / allowed" green.
//
// Deliberately NOT a theme role: `tertiary` follows the wallpaper under Dynamic
// Color, and on Android 12+ that came out yellow-olive on the user's device, so
// a granted permission read as a warning. Fixed tones keep "ok" green in every
// theme, light or dark.
private val SuccessOnLight = Color(0xFF1B6B33)
private val SuccessOnDark = Color(0xFF7DD495)

/** Green for positive status text; picks the tone that reads on this theme. */
@Composable
fun successContentColor(): Color =
    if (MaterialTheme.colorScheme.background.luminance() < 0.5f) SuccessOnDark
    else SuccessOnLight
