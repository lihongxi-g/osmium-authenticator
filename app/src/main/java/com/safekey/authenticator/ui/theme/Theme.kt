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
import androidx.compose.runtime.Immutable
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
 * Semantic iOS Human Interface Guidelines palette used by custom components
 * (grouped inset cells, hairline separators, switches, action sheets, alerts,
 * squircle setting badges).
 */
@Immutable
data class IosPalette(
    val isDark: Boolean,
    val groupedBackground: Color,
    val cardBackground: Color,
    val elevatedBackground: Color,
    val alertBackground: Color,
    val navBarBackground: Color,
    val separator: Color,
    val label: Color,
    val secondaryLabel: Color,
    val tertiaryLabel: Color,
    val chevron: Color,
    val fill: Color,
    val secondaryFill: Color,
    val accent: Color,
    val accentTint: Color,
    val switchOn: Color,
    val switchOff: Color,
    val destructive: Color,
    val destructiveTint: Color,
    val green: Color,
    val greenText: Color,
    val orange: Color,
    val indigo: Color,
    val teal: Color,
    val purple: Color,
    val pink: Color,
    val gray: Color,
    val keySurface: Color
)

val LightIosPalette = IosPalette(
    isDark = false,
    groupedBackground = Color(0xFFF2F2F7),
    cardBackground = Color(0xFFFFFFFF),
    elevatedBackground = Color(0xFFFFFFFF),
    alertBackground = Color(0xFFF7F7F9),
    navBarBackground = Color(0xFFF2F2F7),
    separator = Color(0xFFC6C6C8),
    label = Color(0xFF000000),
    secondaryLabel = Color(0xFF6C6C70),
    tertiaryLabel = Color(0xFFAEAEB2),
    chevron = Color(0xFFC7C7CC),
    fill = Color(0x1F767680),
    secondaryFill = Color(0x14767680),
    accent = Color(0xFF007AFF),
    accentTint = Color(0x1A007AFF),
    switchOn = Color(0xFF34C759),
    switchOff = Color(0xFFE9E9EA),
    destructive = Color(0xFFFF3B30),
    destructiveTint = Color(0x1AFF3B30),
    green = Color(0xFF34C759),
    greenText = Color(0xFF248A3D),
    orange = Color(0xFFFF9500),
    indigo = Color(0xFF5856D6),
    teal = Color(0xFF30B0C7),
    purple = Color(0xFFAF52DE),
    pink = Color(0xFFFF2D55),
    gray = Color(0xFF8E8E93),
    keySurface = Color(0xFFE5E5EA)
)

val DarkIosPalette = IosPalette(
    isDark = true,
    groupedBackground = Color(0xFF000000),
    cardBackground = Color(0xFF1C1C1E),
    elevatedBackground = Color(0xFF2C2C2E),
    alertBackground = Color(0xFF252527),
    navBarBackground = Color(0xFF000000),
    separator = Color(0xFF38383A),
    label = Color(0xFFFFFFFF),
    secondaryLabel = Color(0xFF98989F),
    tertiaryLabel = Color(0xFF636366),
    chevron = Color(0xFF5A5A5E),
    fill = Color(0x3D767680),
    secondaryFill = Color(0x24767680),
    accent = Color(0xFF0A84FF),
    accentTint = Color(0x2E0A84FF),
    switchOn = Color(0xFF30D158),
    switchOff = Color(0xFF39393D),
    destructive = Color(0xFFFF453A),
    destructiveTint = Color(0x2EFF453A),
    green = Color(0xFF30D158),
    greenText = Color(0xFF30D158),
    orange = Color(0xFFFF9F0A),
    indigo = Color(0xFF5E5CE6),
    teal = Color(0xFF40CBE0),
    purple = Color(0xFFBF5AF2),
    pink = Color(0xFFFF375F),
    gray = Color(0xFF8E8E93),
    keySurface = Color(0xFF2C2C2E)
)

val LocalIosPalette = staticCompositionLocalOf { LightIosPalette }

/** Convenience accessor matching MaterialTheme.colorScheme ergonomics. */
val iosPalette: IosPalette
    @Composable get() = LocalIosPalette.current

/**
 * iOS corner radii scale: compact continuous curves instead of Material 3's
 * 28dp rounded dialogs and pills.
 */
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(14.dp)
)

// Core iOS system palette mapped onto Material 3 roles so every standard
// composable inherits authentic grouped backgrounds, crisp white/OLED-dark
// cards, hairline outlines, and Apple blue accents.
private val IosLightScheme = lightColorScheme(
    primary = Color(0xFF007AFF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE5F1FF),
    onPrimaryContainer = Color(0xFF0055B3),
    secondary = Color(0xFF5856D6),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFECEBF9),
    onSecondaryContainer = Color(0xFF3634A3),
    tertiary = Color(0xFF34C759),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFF4E5),
    onTertiaryContainer = Color(0xFF8A4B00),
    background = Color(0xFFF2F2F7),
    onBackground = Color(0xFF000000),
    surface = Color(0xFFF2F2F7),
    onSurface = Color(0xFF000000),
    surfaceVariant = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFF6C6C70),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F7F9),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFE5E5EA),
    outline = Color(0xFFC6C6C8),
    outlineVariant = Color(0xFFD1D1D6),
    error = Color(0xFFFF3B30),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFECEB),
    onErrorContainer = Color(0xFFC0261E)
)

private val IosDarkScheme = darkColorScheme(
    primary = Color(0xFF0A84FF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF142A45),
    onPrimaryContainer = Color(0xFF70B5FF),
    secondary = Color(0xFF5E5CE6),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF23224A),
    onSecondaryContainer = Color(0xFFA2A0FF),
    tertiary = Color(0xFF30D158),
    onTertiary = Color(0xFF000000),
    tertiaryContainer = Color(0xFF3A2B14),
    onTertiaryContainer = Color(0xFFFFBE5C),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF1C1C1E),
    onSurfaceVariant = Color(0xFF98989F),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF141416),
    surfaceContainer = Color(0xFF1C1C1E),
    surfaceContainerHigh = Color(0xFF252527),
    surfaceContainerHighest = Color(0xFF2C2C2E),
    outline = Color(0xFF38383A),
    outlineVariant = Color(0xFF48484A),
    error = Color(0xFFFF453A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFF3A1A18),
    onErrorContainer = Color(0xFFFF7A72)
)

/**
 * Theme strategy: authentic iOS system grouped neutrals and accent colors by
 * default. When Dynamic Color is explicitly turned on (Android 12+), only the
 * primary accent adopts the wallpaper hue while the crisp iOS surfaces and
 * separator contrast remain intact.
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
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val darkTheme = when (themeMode) {
        AppSettings.THEME_LIGHT -> false
        AppSettings.THEME_DARK -> true
        else -> isSystemInDarkTheme()
    }

    val baseScheme = if (darkTheme) IosDarkScheme else IosLightScheme
    val colorScheme = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val dyn = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        baseScheme.copy(
            primary = dyn.primary,
            onPrimary = dyn.onPrimary,
            primaryContainer = dyn.primary.copy(alpha = if (darkTheme) 0.22f else 0.12f),
            onPrimaryContainer = dyn.primary
        )
    } else {
        baseScheme
    }

    val basePalette = if (darkTheme) DarkIosPalette else LightIosPalette
    val palette = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        basePalette.copy(
            accent = colorScheme.primary,
            accentTint = colorScheme.primary.copy(alpha = if (darkTheme) 0.20f else 0.10f)
        )
    } else {
        basePalette
    }

    // App text step, saturated against the system scale. The PIN keypad is a
    // fixed circular grid and cannot grow sideways, so the text has to stop at
    // a combined 2.0 instead of clipping.
    val systemFontScale = LocalDensity.current.fontScale
    val fontScale = remember(fontScaleEnabled, fontScalePercent, systemFontScale) {
        AppSettings.effectiveFontScale(fontScaleEnabled, fontScalePercent, systemFontScale)
    }
    val typeface = remember(fontFamily) { interfaceFontFamily(fontFamily) }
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
        LocalIosPalette provides palette
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = AppShapes,
            typography = typography
        ) {
            val base = ripple(color = if (darkTheme) Color.White else Color.Black)
            val indication = remember(base, latestTick) {
                HapticIndication({ latestTick.value() }, base)
            }
            CompositionLocalProvider(LocalIndication provides indication) {
                content()
            }
        }
    }
}

private val SuccessOnLight = Color(0xFF248A3D)
private val SuccessOnDark = Color(0xFF30D158)

/** Green for positive status text; picks the accessible iOS tone for this theme. */
@Composable
fun successContentColor(): Color =
    if (MaterialTheme.colorScheme.background.luminance() < 0.5f) SuccessOnDark
    else SuccessOnLight
