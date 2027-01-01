package com.safekey.authenticator.ui.components

import android.graphics.Bitmap
import android.view.View
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.safekey.authenticator.R
import com.safekey.authenticator.data.AppSettings
import com.safekey.authenticator.data.LanguagePrefs
import com.safekey.authenticator.ui.dev.DevStrings
import com.safekey.authenticator.ui.screens.LanStrings
import com.safekey.authenticator.ui.screens.LanguageSettingsScreen
import com.safekey.authenticator.ui.screens.PinPadScreen
import com.safekey.authenticator.ui.theme.LocalTopBarBlur
import com.safekey.authenticator.ui.theme.LocalTopBarBlurRadiusDp
import com.safekey.authenticator.ui.theme.SafeKeyTheme
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 31)
class TopBarRenderingTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun scrollingRendersASoftEdgeOnlyWhenBlurIsEnabled() {
        val toggle = mutableStateOf<Boolean?>(null)
        val radiusOverride = mutableStateOf<Int?>(null)
        val target = mutableIntStateOf(0)
        var density = 1f
        compose.setContent {
            density = LocalDensity.current.density
            MaterialTheme(colorScheme = lightColorScheme(background = Color.White)) {
                // Null exercises the default rather than forcing the effect on.
                val enabled = toggle.value ?: LocalTopBarBlur.current
                val radius = radiusOverride.value ?: LocalTopBarBlurRadiusDp.current
                CompositionLocalProvider(
                    LocalTopBarBlur provides enabled,
                    LocalTopBarBlurRadiusDp provides radius
                ) {
                    val scroll = rememberScrollState()
                    LaunchedEffect(target.intValue) { scroll.scrollTo(target.intValue) }
                    Scaffold(topBar = {
                        Box(Modifier.fillMaxWidth().testTag("top-bar")) {
                            SimpleTopBar(title = "Top bar")
                        }
                    }) { padding ->
                        Column(Modifier.fillMaxSize().scrollBelowTopBar(padding, scroll)) {
                            Canvas(Modifier.fillMaxWidth().height(1800.dp)) {
                                val edge = size.width * 0.72f
                                drawRect(Color.Black, Offset(edge, 0f), Size(size.width - edge, 252.dp.toPx()))
                                drawRect(Color.Black, Offset(0f, 320.dp.toPx()), Size(edge, 300.dp.toPx()))
                            }
                        }
                    }
                }
            }
        }

        val rest = capture("01-rest", density)
        compose.runOnIdle { target.intValue = (164 * density).roundToInt() }
        val scrolled = capture("02-scrolled", density)
        compose.runOnIdle { target.intValue = (470 * density).roundToInt() }
        val reversed = capture("03-reversed", density)
        compose.runOnIdle { toggle.value = false }
        val off = capture("04-off", density)
        compose.runOnIdle { toggle.value = true }
        val reEnabled = capture("05-back-on", density)

        assertTrue("Bar should be solid page white at rest: $rest", rest.all { it >= 248 })
        assertTrue("Turning blur off must hide content behind the bar: $off", off.all { it >= 248 })
        assertSoftEdge(scrolled)
        assertSoftEdge(reversed.asReversed())
        assertSoftEdge(reEnabled.asReversed())

        compose.runOnIdle { radiusOverride.value = AppSettings.TOP_BAR_BLUR_RADIUS_MIN_DP }
        val narrow = capture("06-radius-8dp", density)
        compose.runOnIdle { radiusOverride.value = AppSettings.TOP_BAR_BLUR_RADIUS_MAX_DP }
        val wide = capture("07-radius-48dp", density)
        val narrowEdge = abs(narrow[1] - narrow[4])
        val wideEdge = abs(wide[1] - wide[4])
        assertTrue("A wider radius must soften the same edge: 8dp=$narrow 48dp=$wide", narrowEdge > wideEdge + 14)
    }

    @Test
    fun backdropFadesAcrossTheBarEdgeIntoThePage() {
        val dark = mutableStateOf(false)
        val enabled = mutableStateOf(true)
        var density = 1f
        compose.setContent {
            density = LocalDensity.current.density
            val page = if (dark.value) Color.White else Color.Black
            val bar = if (dark.value) Color.Black else Color.White
            MaterialTheme(colorScheme = lightColorScheme(background = bar)) {
                CompositionLocalProvider(LocalTopBarBlur provides enabled.value) {
                    Scaffold(
                        modifier = Modifier.testTag("transition"),
                        topBar = { Box(Modifier.fillMaxWidth().height(64.dp)) }
                    ) {
                        Box(Modifier.fillMaxSize().background(page))
                    }
                }
            }
        }

        fun profile(name: String, dark: Boolean): List<Float> {
            val image = compose.onNodeWithTag("transition").captureToImage()
            saveFrame(name, image)
            val pixels = image.toPixelMap()
            val x = pixels.width / 2
            val edge = (64 * density).roundToInt()
            fun strengthAt(y: Int): Float = pixels[x, y].red.let { if (dark) 1f - it else it }
            if (enabled.value) {
                // Sampling only spaced-apart points missed a bright single-pixel
                // row at the offscreen layer's bottom. Check every physical row
                // and compare each step with the surrounding ones, so a genuine
                // smooth ramp is not mistaken for a seam while a one-row spike
                // still fails.
                val first = edge - (22 * density).roundToInt()
                val last = edge + (52 * density).roundToInt()
                val rows = (first..last).map { strengthAt(it) }
                val diffs = rows.zipWithNext { a, b -> b - a }
                val peak = diffs.indices.maxBy { diffs[it] }
                val neighbours = listOfNotNull(
                    diffs.getOrNull(peak - 2), diffs.getOrNull(peak - 1),
                    diffs.getOrNull(peak + 1), diffs.getOrNull(peak + 2)
                )
                val baseline = neighbours.maxOrNull()?.coerceAtLeast(0f) ?: 0f
                val increase = diffs[peak]
                assertTrue(
                    "The fade must not leave a line at row ${first + peak + 1}: increase=$increase, neighbours=$baseline",
                    increase <= baseline * 2f + 0.012f
                )
            }
            return listOf(-22, -8, -2, 0, 2, 8, 16, 24, 52).map { delta ->
                strengthAt(((64 + delta) * density).roundToInt())
            }
        }

        fun assertSeamless(profile: List<Float>) {
            assertTrue("The frost must extend into the page, then disappear completely: $profile",
                profile[5] >= 0.10f && profile[5] > profile[7] + 0.03f && profile.last() <= 0.01f)
            assertTrue("The tint should ease out without a jump across the edge: $profile",
                profile.zipWithNext().all { (a, b) -> a + 0.01f >= b } &&
                    profile[2] - profile[4] < 0.10f)
            assertTrue("The frost should stay solid behind the bar until its edge: $profile",
                profile[1] >= profile[0] * 0.95f)
        }

        assertSeamless(profile("13-transition-light", dark = false))
        compose.runOnIdle { dark.value = true }
        assertSeamless(profile("14-transition-dark", dark = true))
        compose.runOnIdle { enabled.value = false }
        assertTrue("With blur off, the page must remain untouched below the bar",
            profile("15-transition-off", dark = true).drop(4).all { it <= 0.01f })
    }

    @Test
    fun fixedPaletteMatchesReferenceAndWallpaperColorsStillUseAndroid() {
        val dark = mutableStateOf(false)
        val dynamic = mutableStateOf(false)
        lateinit var actual: ColorScheme
        lateinit var wallpaper: ColorScheme
        compose.setContent {
            val context = LocalContext.current
            val wallpaperScheme = if (dark.value) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            SafeKeyTheme(
                themeMode = if (dark.value) AppSettings.THEME_DARK else AppSettings.THEME_LIGHT,
                dynamicColor = dynamic.value,
                hapticEnabled = false
            ) {
                val colors = MaterialTheme.colorScheme
                SideEffect {
                    actual = colors
                    wallpaper = wallpaperScheme
                }
                Column(Modifier.fillMaxWidth().background(colors.background).testTag("palette")) {
                    Text("Appearance", Modifier.padding(16.dp), color = colors.primary)
                    SettingRow(
                        icon = AppIcons.BlurOn,
                        title = "Gaussian blur",
                        trailing = { Switch(checked = true, onCheckedChange = {}) }
                    )
                    SettingRow(
                        icon = AppIcons.Visibility,
                        title = "Inactive switch",
                        trailing = { Switch(checked = false, onCheckedChange = {}) }
                    )
                }
            }
        }

        compose.runOnIdle {
            assertEquals(Color(0xFF0057C7), actual.primary)
            assertEquals(Color(0xFFFDFBFE), actual.background)
            assertEquals(Color(0xFFDFE2F3), actual.surfaceVariant)
            assertEquals(Color(0xFFD9E2FF), actual.primaryContainer)
        }
        saveFrame("08-fixed-light", compose.onNodeWithTag("palette").captureToImage())
        compose.runOnIdle { dark.value = true }
        compose.runOnIdle {
            assertEquals(Color(0xFFB0C6FF), actual.primary)
            assertEquals(Color(0xFF002B6F), actual.onPrimary)
            assertEquals(Color(0xFF10131C), actual.background)
            assertEquals(Color(0xFF424554), actual.surfaceVariant)
        }
        saveFrame("09-fixed-dark", compose.onNodeWithTag("palette").captureToImage())
        compose.runOnIdle { dynamic.value = true }
        compose.runOnIdle {
            assertEquals(wallpaper.primary, actual.primary)
            assertEquals(wallpaper.surfaceVariant, actual.surfaceVariant)
        }
        compose.runOnIdle { dark.value = false }
        compose.runOnIdle {
            assertEquals(wallpaper.primary, actual.primary)
            assertEquals(wallpaper.surfaceVariant, actual.surfaceVariant)
        }
    }

    @Test
    fun settingsPreviewUpdatesAsItsRadiusChanges() {
        val radius = mutableIntStateOf(8)
        val enabled = mutableStateOf(true)
        compose.setContent {
            MaterialTheme(colorScheme = lightColorScheme(
                primary = Color.Black,
                primaryContainer = Color.White,
                background = Color.White
            )) {
                TopBarBlurPreview(
                    label = "Preview",
                    enabled = enabled.value,
                    radiusDp = radius.intValue,
                    modifier = Modifier.fillMaxWidth().testTag("preview")
                )
            }
        }

        fun captureEdge(name: String): Int {
            val image = compose.onNodeWithTag("preview").captureToImage()
            saveFrame(name, image)
            val pixels = image.toPixelMap()
            val y = (pixels.height * 0.22f).roundToInt()
            val a = (pixels.width * 0.61f).roundToInt()
            val b = (pixels.width * 0.67f).roundToInt()
            return (abs(pixels[a, y].red - pixels[b, y].red) * 255f).roundToInt()
        }

        val narrow = captureEdge("10-preview-8dp")
        compose.runOnIdle { radius.intValue = 48 }
        val wide = captureEdge("11-preview-48dp")
        assertTrue("Preview must respond to radius changes: 8dp=$narrow 48dp=$wide", narrow > wide + 12)
        compose.runOnIdle { enabled.value = false }
        val off = captureEdge("12-preview-off")
        assertTrue("Preview bar should hide the sample when disabled: $off", off <= 2)
    }

    @Test
    fun arabicLanguageChoiceAndBackButtonWorkAt320dpWithLargeText() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val localized = LanguagePrefs.localizedContext(context, Locale.forLanguageTag("ar-EG"))
        assertEquals(View.LAYOUT_DIRECTION_RTL, localized.resources.configuration.layoutDirection)
        assertEquals("الحسابات", localized.getString(R.string.accounts_title))
        assertEquals("وضع المطوّر", DevStrings.forLanguageTag("ar-EG").sectionTitle)
        assertEquals("مخاطر الشبكة المحلية", LanStrings.forContext(localized).riskTitle)
        var chosen: String? = null
        var wentBack = false
        compose.setContent {
            CompositionLocalProvider(
                LocalContext provides localized,
                LocalResources provides localized.resources,
                LocalConfiguration provides localized.resources.configuration,
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.5f)
            ) {
                SafeKeyTheme(
                    themeMode = AppSettings.THEME_LIGHT,
                    dynamicColor = false,
                    hapticEnabled = false
                ) {
                    // The renderer is tested separately with a pixel fixture.
                    CompositionLocalProvider(LocalTopBarBlur provides false) {
                        Box(Modifier.width(320.dp).testTag("arabic-language")) {
                            LanguageSettingsScreen(
                                onBack = { wentBack = true },
                                onLanguageChanged = { chosen = it }
                            )
                        }
                    }
                }
            }
        }

        val title = compose.onNodeWithText("اللغة").assertIsDisplayed()
        val back = compose.onNodeWithContentDescription("رجوع").assertIsDisplayed()
        assertTrue("Back button belongs on the right in Arabic",
            back.getUnclippedBoundsInRoot().left >= title.getUnclippedBoundsInRoot().right)
        saveFrame("16-arabic-language", compose.onNodeWithTag("arabic-language").captureToImage())
        val arabic = compose.onNodeWithText("العربية").performScrollTo().assertIsDisplayed()
        arabic.performClick()
        compose.runOnIdle { assertEquals("ar", chosen) }
        back.performClick()
        compose.runOnIdle { assertTrue(wentBack) }
    }

    @Test
    fun pinKeypadKeepsNumericOrderInArabicLayout() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val localized = LanguagePrefs.localizedContext(context, Locale.forLanguageTag("ar"))
        var entered = ""
        compose.setContent {
            CompositionLocalProvider(
                LocalContext provides localized,
                LocalResources provides localized.resources,
                LocalLayoutDirection provides LayoutDirection.Rtl
            ) {
                Box(Modifier.width(320.dp).testTag("arabic-pin")) {
                    PinPadScreen(
                        title = stringResource(R.string.pin_verify_title),
                        onPinEntered = { entered = it }
                    )
                }
            }
        }
        val one = compose.onNodeWithText("1").assertIsDisplayed()
        val three = compose.onNodeWithText("3").assertIsDisplayed()
        assertTrue("Numeric keypad must not be mirrored",
            one.getUnclippedBoundsInRoot().left < three.getUnclippedBoundsInRoot().left)
        saveFrame("17-arabic-pin", compose.onNodeWithTag("arabic-pin").captureToImage())
        (1..6).forEach { compose.onNodeWithText(it.toString()).performClick() }
        compose.runOnIdle { assertEquals("123456", entered) }
    }

    private fun capture(name: String, density: Float): List<Int> {
        val image = compose.onNodeWithTag("top-bar").captureToImage()
        saveFrame(name, image)
        val pixels = image.toPixelMap()
        val edge = pixels.width * 0.72f
        val y = (pixels.height * 0.60f).roundToInt()
        return listOf(-36, -9, -2, 2, 9, 36).map { offsetDp ->
            val x = (edge + offsetDp * density).roundToInt()
            (pixels[x, y].red * 255f).roundToInt()
        }
    }

    private fun assertSoftEdge(red: List<Int>) {
        val span = red.first() - red.last()
        assertTrue("The bar must show a visible contribution from the page: $red", span >= 60)
        assertTrue("A sharp edge with tint is not blur: $red", abs(red[2] - red[3]) < span / 2)
        assertTrue("The blend must spread on both sides of the edge: $red",
            red[0] - red[1] >= 12 && red[4] - red[5] >= 12)
    }

    private fun saveFrame(name: String, image: ImageBitmap) {
        val output = InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir("top-bar")
            ?: return
        File(output, "$name.png").outputStream().use { image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
