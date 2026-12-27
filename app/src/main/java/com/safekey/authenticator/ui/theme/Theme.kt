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

// Fixed palette for Dynamic Color off or unavailable. Match the reference
// screens' accent, card, page, switch and FAB colors as separate M3 roles.
private val FallbackLight = lightColorScheme(
    primary = Color(0xFF0057C7),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9E2FF),
    onPrimaryContainer = Color(0xFF051A40),
    secondary = Color(0xFF555F79),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDBE3FF),
    onSecondaryContainer = Color(0xFF141B2E),
    tertiary = Color(0xFF386577),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFBEEBFF),
    onTertiaryContainer = Color(0xFF001F2B),
    background = Color(0xFFFDFBFE),
    onBackground = Color(0xFF1A1B24),
    surface = Color(0xFFFDFBFE),
    onSurface = Color(0xFF1A1B24),
    surfaceVariant = Color(0xFFDFE2F3),
    onSurfaceVariant = Color(0xFF424556),
    surfaceTint = Color(0xFF0057C7),
    inverseSurface = Color(0xFF2F303A),
    inverseOnSurface = Color(0xFFF0F0FA),
    inversePrimary = Color(0xFFB0C6FF),
    outline = Color(0xFF737787),
    outlineVariant = Color(0xFFC3C6D7),
    surfaceBright = Color(0xFFFDFBFE),
    surfaceDim = Color(0xFFDADAE5),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6F5FC),
    surfaceContainer = Color(0xFFF0EFF7),
    surfaceContainerHigh = Color(0xFFEAEAF2),
    surfaceContainerHighest = Color(0xFFE4E4EF)
)
private val FallbackDark = darkColorScheme(
    primary = Color(0xFFB0C6FF),
    onPrimary = Color(0xFF002B6F),
    primaryContainer = Color(0xFF00429B),
    onPrimaryContainer = Color(0xFFD9E2FF),
    secondary = Color(0xFFBCC7E4),
    onSecondary = Color(0xFF273047),
    secondaryContainer = Color(0xFF3D475E),
    onSecondaryContainer = Color(0xFFDBE3FF),
    tertiary = Color(0xFFA3CDE1),
    onTertiary = Color(0xFF003544),
    tertiaryContainer = Color(0xFF204D5E),
    onTertiaryContainer = Color(0xFFBEEBFF),
    background = Color(0xFF10131C),
    onBackground = Color(0xFFE1E3F2),
    surface = Color(0xFF10131C),
    onSurface = Color(0xFFE1E3F2),
    surfaceVariant = Color(0xFF424554),
    onSurfaceVariant = Color(0xFFC3C6D7),
    surfaceTint = Color(0xFFB0C6FF),
    inverseSurface = Color(0xFFE1E3F2),
    inverseOnSurface = Color(0xFF2F303A),
    inversePrimary = Color(0xFF0057C7),
    outline = Color(0xFF8D909F),
    outlineVariant = Color(0xFF424554),
    surfaceBright = Color(0xFF373945),
    surfaceDim = Color(0xFF10131C),
    surfaceContainerLowest = Color(0xFF0C0E16),
    surfaceContainerLow = Color(0xFF181A24),
    surfaceContainer = Color(0xFF1C1E28),
    surfaceContainerHigh = Color(0xFF272935),
    surfaceContainerHighest = Color(0xFF31333F)
)

/** Whether top bars draw a blurred page backdrop. Enabled by default. */
val LocalTopBarBlur = staticCompositionLocalOf { true }
val LocalTopBarBlurRadiusDp = staticCompositionLocalOf { AppSettings.TOP_BAR_BLUR_RADIUS_DEFAULT_DP }

/** Use wallpaper colors when selected and supported, or Osmium's fixed blue palette. */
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
    topBarBlurRadiusDp: Int = AppSettings.TOP_BAR_BLUR_RADIUS_DEFAULT_DP,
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
        LocalTopBarBlur provides topBarBlur,
        LocalTopBarBlurRadiusDp provides topBarBlurRadiusDp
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
