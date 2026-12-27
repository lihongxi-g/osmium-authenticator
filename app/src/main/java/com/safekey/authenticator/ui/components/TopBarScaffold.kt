package com.safekey.authenticator.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.systemBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.safekey.authenticator.ui.theme.LocalTopBarBlur
import kotlin.math.ceil

private val TopBarBlurRadius = 28.dp
private val TopBarFadeHeight = 14.dp
private const val TopBarSampleScale = 0.5f

/**
 * Drop-in replacement for Material 3's [androidx.compose.material3.Scaffold]
 * whose top bar sits on a translucent, blurred backdrop of the page content.
 *
 * The body is laid out full-screen underneath the bar and recorded into a
 * [GraphicsLayer]; the bar draws that recording back with a Gaussian blur
 * (Android 12+) plus a page-colour tint, so rows scrolling behind it read as
 * frosted glass instead of being cut off by a flat band. With the blur switch
 * off (or on Android 11 and older, where RenderEffect does not exist) the bar
 * paints the plain background colour like before.
 *
 * The padding passed to [content] keeps the old Scaffold contract: top is the
 * full height of the bar (including the status bar), bottom and sides are the
 * system-bar insets. [scrollBelowTopBar] turns the top inset into scrolling
 * content padding so the body can slide under the bar.
 */
@Composable
fun Scaffold(
    topBar: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    modifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit
) {
    val sourceLayer = if (LocalTopBarBlur.current && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        rememberGraphicsLayer()
    } else {
        null
    }
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val systemBars = WindowInsets.systemBars
    val background = MaterialTheme.colorScheme.background

    SubcomposeLayout(
        modifier
            .fillMaxSize()
            .background(background)
    ) { constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val loose = constraints.copy(minWidth = 0, minHeight = 0)

        val topBarPlaceables = subcompose("topBar") {
            Box(Modifier.fillMaxWidth()) {
                if (sourceLayer != null) {
                    TopBarBackdrop(
                        source = sourceLayer,
                        background = background,
                        modifier = Modifier.matchParentSize()
                    )
                } else {
                    Box(Modifier.matchParentSize().background(background))
                }
                topBar()
            }
        }.map { it.measure(loose) }
        val topBarHeight = topBarPlaceables.maxOfOrNull { it.height } ?: 0

        val insetLeft = systemBars.getLeft(density, layoutDirection)
        val insetRight = systemBars.getRight(density, layoutDirection)
        val insetBottom = systemBars.getBottom(density)
        val padding = with(density) {
            PaddingValues(
                start = insetLeft.toDp(),
                top = topBarHeight.toDp(),
                end = insetRight.toDp(),
                bottom = insetBottom.toDp()
            )
        }

        val bodyPlaceables = subcompose("body") {
            Box(
                modifier = if (sourceLayer != null) {
                    Modifier.fillMaxSize().topBarBackdropSource(sourceLayer, background)
                } else {
                    Modifier.fillMaxSize()
                }
            ) {
                content(padding)
            }
        }.map { it.measure(constraints) }

        val fabPlaceables = subcompose("fab") { floatingActionButton() }
            .map { it.measure(loose) }
        val fab = fabPlaceables.firstOrNull { it.width > 0 && it.height > 0 }

        layout(width, height) {
            bodyPlaceables.forEach { it.placeRelative(0, 0) }
            topBarPlaceables.forEach { it.placeRelative(0, 0) }
            if (fab != null) {
                val margin = 16.dp.roundToPx()
                fab.placeRelative(
                    x = (width - fab.width - margin).coerceAtLeast(0),
                    y = (height - fab.height - margin - insetBottom).coerceAtLeast(0)
                )
            }
        }
    }
}

/**
 * Records the composable's content into [layer] and draws it normally. The
 * recording is what the top bar replays, blurred and clipped to its own bounds.
 */
private fun Modifier.topBarBackdropSource(layer: GraphicsLayer, background: Color): Modifier =
    drawWithContent {
        if (size.isEmpty() || !drawContext.canvas.nativeCanvas.isHardwareAccelerated) {
            drawContent()
            return@drawWithContent
        }
        // Use the DrawScope overload: it redirects this ContentDrawScope to the
        // recording canvas. The GraphicsLayer member overload leaves drawContent()
        // on the window canvas, so the backdrop would only sample an empty layer.
        layer.record {
            drawRect(background)
            this@drawWithContent.drawContent()
        }
        drawLayer(layer)
    }

@Composable
private fun TopBarBackdrop(
    source: GraphicsLayer,
    background: Color,
    modifier: Modifier = Modifier
) {
    val sample = rememberGraphicsLayer()
    Box(
        modifier
            // Confine DstIn to the backdrop. The bar's labels and buttons are
            // drawn by the next sibling, outside this layer.
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithCache {
                val radius = TopBarBlurRadius.toPx()
                val sampleRadius = radius * TopBarSampleScale
                val tint = background.copy(alpha = if (background.luminance() < 0.5f) 0.66f else 0.54f)
                // Give the Gaussian kernel real page pixels below the band. The
                // final composite still clips to the bar, not the larger sample.
                val sampleSize = IntSize(
                    ceil(size.width * TopBarSampleScale).toInt(),
                    ceil((size.height + 2f * radius) * TopBarSampleScale).toInt()
                )
                sample.clip = true
                sample.renderEffect = BlurEffect(sampleRadius, sampleRadius, TileMode.Clamp)
                val fade = Brush.verticalGradient(
                    colors = listOf(Color.Black, Color.Transparent),
                    startY = (size.height - TopBarFadeHeight.toPx()).coerceAtLeast(0f),
                    endY = size.height
                )
                onDrawBehind {
                    if (size.isEmpty()) return@onDrawBehind
                    if (source.size.width == 0 || !drawContext.canvas.nativeCanvas.isHardwareAccelerated) {
                        drawRect(background)
                        return@onDrawBehind
                    }
                    sample.record(this, layoutDirection, sampleSize) {
                        drawRect(background)
                        scale(TopBarSampleScale, TopBarSampleScale, pivot = Offset.Zero) {
                            drawLayer(source)
                        }
                        drawRect(tint)
                    }
                    scale(1f / TopBarSampleScale, 1f / TopBarSampleScale, pivot = Offset.Zero) {
                        drawLayer(sample)
                    }
                    drawRect(brush = fade, blendMode = BlendMode.DstIn)
                }
            }
    )
}
