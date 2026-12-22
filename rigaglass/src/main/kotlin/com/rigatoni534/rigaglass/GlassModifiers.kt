package com.rigatoni534.rigaglass

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight

/*
 * The glass itself, built on Kyant's Backdrop library (github.com/Kyant0/AndroidLiquidGlass,
 * Apache 2.0). Lens bending needs Android 13, blur Android 12; older phones get tinted
 * see-through glass.
 */

/** The light catching a pane's rim from the top left: specular, not an outline. */
internal val PaneHighlight = Highlight(width = 1.dp, alpha = 0.6f)

/** How much of a tint survives at a given clarity: 1.35 when frosted down to 0.65 when clear. */
internal fun clarityScale(clarity: Float): Float = 1.35f - 0.7f * clarity.coerceIn(0f, 1f)

/**
 * Liquid glass in [shape]: blurs, bends and tints whatever is behind. Works on any composable.
 * Does nothing when glass is off, so give the element its normal background in that case.
 *
 * Only corner-based shapes (rounded rectangles, circles) bend at the edges; others just blur.
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape,
    tint: Color = MaterialTheme.colorScheme.surfaceContainer,
    tintAlpha: Float = 0.38f,
    blur: Dp = 3.dp,
    refraction: Dp = 14.dp,
): Modifier {
    if (!glassActive()) return this
    val backdrop = LocalLiquidGlass.current ?: return glassFill(shape, tint, tintAlpha, semantic = false)
    return glassOver(backdrop, shape, tint, tintAlpha, blur, refraction)
}

/**
 * A solid [color] fill that turns to glass when glass is on: icon badges, chips and the like.
 */
@Composable
fun Modifier.glassBackground(color: Color, shape: Shape): Modifier =
    if (glassActive() && !LocalGlassStyle.current.faithful) glassFill(shape, color, 0.75f, refraction = 8.dp)
    else background(color, shape)

/**
 * Glass over a [backdrop] you recorded yourself, following [LocalGlassStyle]. Most apps want
 * [liquidGlass] instead. The element must not be drawn inside [backdrop].
 *
 * @param respectClarity whether the style's clarity thins the tint. Off for controls, which keep their color.
 * @param sheen light on the rim even without a [highlight].
 */
@Composable
fun Modifier.glassOver(
    backdrop: Backdrop,
    shape: Shape,
    tint: Color,
    tintAlpha: Float = 0.38f,
    blur: Dp = 3.dp,
    refraction: Dp = 14.dp,
    highlight: Highlight? = null,
    layerBlock: (GraphicsLayerScope.() -> Unit)? = null,
    respectClarity: Boolean = true,
    sheen: Boolean = false,
): Modifier {
    val look = LocalGlassStyle.current
    // The lens only knows rounded rectangles; other shapes skip the bend.
    val bends = shape is CornerBasedShape && look.bend > 0.01f
    val alpha = (tintAlpha * (if (respectClarity) clarityScale(look.clarity) else 1f)).coerceIn(0f, 1f)
    return drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            vibrancy()
            val b = blur.toPx() * look.blur
            if (b > 0.1f) blur(b)
            if (bends) lens(refraction.toPx() * look.bend, refraction.toPx() * 2f * look.bend, chromaticAberration = look.rainbow)
        },
        highlight = (highlight ?: if (sheen || look.faithful) PaneHighlight else null)?.let { h -> { h } },
        shadow = null,
        layerBlock = layerBlock,
        onDrawSurface = {
            if (alpha > 0f) drawRect(tint.copy(alpha = tint.alpha * alpha))
        },
    )
}

/**
 * Glass fill in [shape], tinted [tint]. [lift] (0..1) is the press: the glass swells, bends more
 * and catches a little light on its edge. [semantic] tints (switches, buttons, accents) keep their
 * color at any clarity; only panes go clear.
 */
@Composable
internal fun Modifier.glassFill(
    shape: Shape,
    tint: Color,
    tintAlpha: Float,
    lift: Float = 0f,
    blur: Dp = 3.dp,
    refraction: Dp = 12.dp,
    semantic: Boolean = true,
): Modifier {
    val backdrop = LocalLiquidGlass.current
    val sc = 1f + 0.06f * lift
    if (backdrop == null) {
        val a = (tintAlpha * (if (semantic) 1f else clarityScale(LocalGlassStyle.current.clarity)) + 0.12f).coerceIn(0.08f, 1f)
        return graphicsLayer {
            scaleX = sc
            scaleY = sc
        }.background(tint.copy(alpha = tint.alpha * a), shape)
    }
    return glassOver(
        backdrop, shape, tint, tintAlpha, blur, refraction * (1f + 0.7f * lift),
        highlight = if (lift > 0.02f) Highlight(alpha = 0.45f * lift) else null,
        layerBlock = {
            scaleX = sc
            scaleY = sc
        },
        respectClarity = !semantic,
        sheen = !semantic,
    )
}

/**
 * The tint a pane of glass uses for [color]: the theme's plain container greys become a thin
 * neutral smoke (so the glass reads as clear, not dirty), while real accent colors stay.
 */
@Composable
internal fun paneTint(color: Color): Pair<Color, Float> {
    val c = MaterialTheme.colorScheme
    val plain = color == c.surface || color == c.background || color == c.surfaceVariant ||
        color == c.surfaceContainerLowest || color == c.surfaceContainerLow || color == c.surfaceContainer ||
        color == c.surfaceContainerHigh || color == c.surfaceContainerHighest || color == c.surfaceBright || color == c.surfaceDim
    if (!plain) return color to 0.5f
    return (LocalGlassBase.current.takeIf { it != Color.Transparent } ?: c.surface) to 0.28f
}
