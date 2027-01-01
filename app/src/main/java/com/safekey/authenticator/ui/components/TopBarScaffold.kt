package com.safekey.authenticator.ui.components

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.safekey.authenticator.ui.theme.LocalTopBarBlur
import com.safekey.authenticator.ui.theme.LocalTopBarBlurRadiusDp
import kotlin.math.ceil

// The frost stays essentially solid behind the bar and only eases out past
// its bottom edge. A short lead lets the mask begin above the edge without a
// visible start line.
private val TopBarFadeLead = 6.dp
private const val TopBarFadeStops = 64
private const val TopBarSampleScale = 0.5f

// The wider the blur, the farther the frost eases into the sharp content.
// Cap the work to a short strip even at the maximum radius.
private fun topBarFadeTail(radiusDp: Int) =
    (18f + 0.45f * radiusDp).coerceIn(22f, 40f).dp

/**
 * Smootherstep falloff from 1 to 0. Both ends are flat in value, slope and
 * curvature, so the faintest and strongest parts of the frost blend into the
 * bar and the page without a Mach band or a visible end line.
 */
private fun topBarFadeAlpha(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return 1f - x * x * x * (x * (x * 6f - 15f) + 10f)
}

internal fun supportsTopBarBlur(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Composable
private fun rememberTopBarBackdropSource(enabled: Boolean): GraphicsLayer? =
    if (enabled && supportsTopBarBlur()) rememberGraphicsLayer() else null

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
    val sourceLayer = rememberTopBarBackdropSource(LocalTopBarBlur.current)
    val radiusDp = LocalTopBarBlurRadiusDp.current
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
                if (sourceLayer == null) Box(Modifier.matchParentSize().background(background))
                topBar()
            }
        }.map { it.measure(loose) }
        val topBarHeight = topBarPlaceables.maxOfOrNull { it.height } ?: 0

        val rtl = layoutDirection == LayoutDirection.Rtl
        val insetLeft = systemBars.getLeft(density, layoutDirection)
        val insetRight = systemBars.getRight(density, layoutDirection)
        val insetBottom = systemBars.getBottom(density)
        val padding = with(density) {
            PaddingValues(
                start = (if (rtl) insetRight else insetLeft).toDp(),
                top = topBarHeight.toDp(),
                end = (if (rtl) insetLeft else insetRight).toDp(),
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

        // Paint the frost behind the bar but over the body, without adding
        // the fade tail to the bar's measured height or scroll/touch insets.
        val backdropPlaceables = if (sourceLayer != null && topBarHeight > 0) {
            val barHeight = with(density) { topBarHeight.toDp() }
            subcompose("backdrop") {
                TopBarBackdrop(
                    source = sourceLayer,
                    background = background,
                    radiusDp = radiusDp,
                    barHeight = barHeight,
                    modifier = Modifier.fillMaxWidth().height(barHeight + topBarFadeTail(radiusDp))
                )
            }.map { it.measure(loose) }
        } else {
            emptyList()
        }

        val fabPlaceables = subcompose("fab") { floatingActionButton() }
            .map { it.measure(loose) }
        val fab = fabPlaceables.firstOrNull { it.width > 0 && it.height > 0 }

        layout(width, height) {
            bodyPlaceables.forEach { it.placeRelative(0, 0) }
            backdropPlaceables.forEach { it.placeRelative(0, 0) }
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

/** A synthetic sample rendered by the same backdrop code as real top bars. */
@Composable
internal fun TopBarBlurPreview(
    label: String,
    enabled: Boolean,
    radiusDp: Int,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val source = rememberTopBarBackdropSource(enabled)
    val barHeight = 48.dp
    Box(modifier.height(104.dp).clipToBounds().background(scheme.background)) {
        val sample = Modifier.matchParentSize()
        Canvas(if (source != null) sample.topBarBackdropSource(source, scheme.background) else sample) {
            val splitY = size.height * 0.30f
            val accentWidth = size.width * 0.36f
            val accentStart = if (layoutDirection == LayoutDirection.Rtl) 0f else size.width - accentWidth
            drawRect(scheme.primaryContainer, Offset(0f, splitY), Size(size.width, size.height - splitY))
            drawRect(scheme.primary, Offset(accentStart, 0f), Size(accentWidth, size.height))
        }
        if (source != null) {
            TopBarBackdrop(
                source, scheme.background, radiusDp, barHeight,
                Modifier.fillMaxWidth().height(barHeight + topBarFadeTail(radiusDp))
            )
        }
        Box(Modifier.fillMaxWidth().height(barHeight), contentAlignment = Alignment.CenterStart) {
            if (source == null) Box(Modifier.matchParentSize().background(scheme.background))
            Text(
                text = label,
                modifier = Modifier.fillMaxWidth(0.64f).padding(horizontal = 12.dp),
                color = scheme.onBackground,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Records the composable's content into [layer] and draws it normally. The
 * recording is what the top bar replays, blurred and faded into the page.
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
    radiusDp: Int,
    barHeight: Dp,
    modifier: Modifier
) {
    val sample = rememberGraphicsLayer()
    Box(
        modifier
            // Confine DstIn to the backdrop. The bar's labels and buttons are
            // drawn by the next sibling, outside this layer.
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithCache {
                if (size.isEmpty()) return@drawWithCache onDrawBehind {}
                val barHeightPx = barHeight.toPx()
                val radius = radiusDp.dp.toPx()
                val sampleRadius = radius * TopBarSampleScale
                val tint = background.copy(alpha = if (background.luminance() < 0.5f) 0.66f else 0.54f)
                // Give the kernel real pixels past even the end of the fade.
                // Only the strip above that boundary is composited over the page.
                val sampleSize = IntSize(
                    ceil(size.width * TopBarSampleScale).toInt(),
                    ceil((size.height + 2f * radius) * TopBarSampleScale).toInt()
                )
                sample.clip = true
                sample.renderEffect = BlurEffect(sampleRadius, sampleRadius, TileMode.Clamp)
                // Leave a clear pixel guard at the offscreen edge: the GPU
                // can partially blend the last row of a full-size DstIn mask.
                val fadeEnd = (barHeightPx + topBarFadeTail(radiusDp).toPx())
                    .coerceAtMost(size.height - minOf(2f, size.height * 0.25f))
                    .coerceAtLeast(barHeightPx + 1f)
                val fadeStart = (barHeightPx - TopBarFadeLead.toPx())
                    .coerceAtLeast(0f)
                    .coerceAtMost(fadeEnd - 1f)
                // Enough stops that the sampled curve is itself smooth; a
                // handful of hand-tuned stops leaves visible bands (Mach
                // bands) where the slope changes.
                val stops = Array(TopBarFadeStops + 1) { index ->
                    val t = index / TopBarFadeStops.toFloat()
                    t to Color.Black.copy(alpha = topBarFadeAlpha(t))
                }
                val fade = Brush.verticalGradient(
                    *stops,
                    startY = fadeStart,
                    endY = fadeEnd
                )
                onDrawBehind {
                    if (source.size.width == 0 || !drawContext.canvas.nativeCanvas.isHardwareAccelerated) {
                        drawRect(background, size = Size(size.width, barHeightPx.coerceAtMost(size.height)))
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
                    // Overscan the mask geometry; its transparent tail must
                    // fully clear the boundary of the offscreen layer too.
                    drawRect(
                        brush = fade,
                        topLeft = Offset(-2f, -2f),
                        size = Size(size.width + 4f, size.height + 4f),
                        blendMode = BlendMode.DstIn
                    )
                }
            }
    )
}
