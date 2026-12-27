package com.safekey.authenticator.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.safekey.authenticator.ui.theme.LocalTopBarBlur
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt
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
        val target = mutableIntStateOf(0)
        var density = 1f
        compose.setContent {
            density = LocalDensity.current.density
            MaterialTheme(colorScheme = lightColorScheme(background = Color.White)) {
                // Null exercises the default rather than forcing the effect on.
                val enabled = toggle.value ?: LocalTopBarBlur.current
                CompositionLocalProvider(LocalTopBarBlur provides enabled) {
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
