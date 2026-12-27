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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.safekey.authenticator.ui.theme.LocalTopBarBlur
import kotlin.math.roundToInt

private val TopBarBlurRadius = 28.dp

/** How much of the page colour the blurred bar keeps on top of the blur. */
private const val TopBarTintAlpha = 0.78f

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
    val blur = LocalTopBarBlur.current && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val sourceLayer = rememberGraphicsLayer()
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val systemBars = WindowInsets.systemBars
    val background = MaterialTheme.colorScheme.background
    val blurEffect: RenderEffect? = if (blur) {
        val radiusPx = with(density) { TopBarBlurRadius.toPx() }
        remember(radiusPx) { BlurEffect(radiusPx, radiusPx, TileMode.Clamp) }
    } else {
        null
    }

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
                if (blurEffect != null) {
                    TopBarBackdrop(
                        source = sourceLayer,
                        effect = blurEffect,
                        tint = background.copy(alpha = TopBarTintAlpha),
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
                modifier = if (blurEffect != null) {
                    Modifier.fillMaxSize().topBarBackdropSource(sourceLayer)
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
private fun Modifier.topBarBackdropSource(layer: GraphicsLayer): Modifier = drawWithContent {
    val content = this
    val width = size.width.roundToInt()
    val height = size.height.roundToInt()
    if (width > 0 && height > 0) {
        layer.record(this, layoutDirection, IntSize(width, height)) {
            content.drawContent()
        }
        drawLayer(layer)
    } else {
        drawContent()
    }
}

/** Blurred copy of the page content under the bar, tinted like the page surface. */
@Composable
private fun TopBarBackdrop(
    source: GraphicsLayer,
    effect: RenderEffect,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val layer = rememberGraphicsLayer()
    Box(
        modifier.drawWithContent {
            val width = size.width.roundToInt()
            val height = size.height.roundToInt()
            if (width > 0 && height > 0) {
                // Record the page slice under the bar into a fresh layer, put the
                // RenderEffect on that layer, then draw it — the backdrop blur
                // pattern Miuix uses (record + layer.renderEffect + drawLayer).
                layer.record(this, layoutDirection, IntSize(width, height)) {
                    clipRect(0f, 0f, width.toFloat(), height.toFloat()) {
                        drawLayer(source)
                    }
                }
                layer.clip = true
                layer.renderEffect = effect
                layer.topLeft = IntOffset.Zero
                drawLayer(layer)
                drawRect(tint)
            }
        }
    )
}
