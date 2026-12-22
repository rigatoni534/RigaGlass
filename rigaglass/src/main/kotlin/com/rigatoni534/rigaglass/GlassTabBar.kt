package com.rigatoni534.rigaglass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.highlight.Highlight
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * A floating glass tab bar: a capsule of glass over the page, with a smaller glass pill on the
 * picked tab. The pill stretches like a drop of liquid as it moves, and you can grab it and slide
 * it along: it lifts and magnifies under your finger, then settles on the nearest tab.
 *
 * Put it in [GlassScaffold]'s `bottomBar`, which gives it the page to bend. With glass off it's the
 * same bar in solid Material colors.
 *
 * @param item a tab's icon and label. Its content color is already set for the selected state.
 */
@Composable
fun GlassTabBar(
    count: Int,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    item: @Composable (index: Int, selected: Boolean) -> Unit,
) {
    require(count > 0) { "GlassTabBar needs at least one tab" }
    val colors = MaterialTheme.colorScheme
    val backdrop = LocalLiquidGlass.current
    val scope = rememberCoroutineScope()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // The gesture outlives recompositions, so it has to read these fresh.
    val current by rememberUpdatedState(selected)
    val select by rememberUpdatedState(onSelect)
    // Where the pill is, in tabs (0 = first tab). Fractions while it slides.
    val pos = remember { Animatable(selected.toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    val settle = remember { spring<Float>(dampingRatio = 0.6f, stiffness = 360f) }
    LaunchedEffect(selected) { if (!dragging) pos.animateTo(selected.toFloat(), settle) }
    // Held: the pill swells up and bends more, like a lens lifted off the bar.
    val lift by animateFloatAsState(if (dragging) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 500f), label = "pillLift")
    val shown = pos.value.roundToInt().coerceIn(0, count - 1)
    Box(modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 18.dp, vertical = 10.dp)) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(64.dp)
                .then(
                    if (backdrop == null) Modifier.background(colors.surfaceContainer, CircleShape)
                    else Modifier.glassOver(backdrop, CircleShape, colors.surfaceContainer, tintAlpha = 0.5f, blur = 8.dp, refraction = 20.dp, highlight = Highlight(alpha = 0.3f)),
                )
                .pointerInput(count, rtl) {
                    val tabPx = size.width / count.toFloat()
                    var target = 0f
                    fun release() {
                        val t = target.roundToInt().coerceIn(0, count - 1)
                        dragging = false
                        scope.launch { pos.animateTo(t.toFloat(), settle) }
                        if (t != current) select(t)
                    }
                    detectHorizontalDragGestures(
                        onDragStart = { at ->
                            dragging = true
                            // The pill jumps to your finger.
                            val x = if (rtl) size.width - at.x else at.x
                            target = (x / tabPx - 0.5f).coerceIn(0f, count - 1f)
                            scope.launch { pos.animateTo(target, spring(0.7f, 900f)) }
                        },
                        onDragEnd = ::release,
                        onDragCancel = ::release,
                    ) { change, dx ->
                        change.consume()
                        target = (target + (if (rtl) -dx else dx) / tabPx).coerceIn(-0.25f, count - 0.75f)
                        val to = target
                        scope.launch { pos.snapTo(to) }
                    }
                }
                .selectableGroup(),
        ) {
            val w = maxWidth / count
            // Stretch along the way it's going, faster = longer and thinner, like a drop of liquid.
            val stretch = (abs(pos.velocity) * 0.07f).coerceAtMost(0.5f)
            val sx = 1f + stretch + lift * 0.16f
            val sy = 1f - stretch * 0.28f + lift * 0.16f
            Box(
                Modifier
                    .offset(x = w * pos.value)
                    .width(w)
                    .fillMaxHeight()
                    .padding(5.dp)
                    .then(
                        if (backdrop == null) {
                            Modifier.graphicsLayer {
                                scaleX = sx
                                scaleY = sy
                            }.background(colors.secondaryContainer, CircleShape)
                        } else {
                            Modifier.glassOver(
                                backdrop, CircleShape, colors.onSurface,
                                tintAlpha = 0.14f * (1f - lift * 0.6f), blur = 2.dp * (1f - lift).coerceAtLeast(0f), refraction = 12.dp + 10.dp * lift,
                                highlight = if (lift > 0.05f) Highlight(alpha = 0.5f * lift) else null,
                                layerBlock = {
                                    scaleX = sx
                                    scaleY = sy
                                },
                            )
                        },
                    ),
            )
            Row(Modifier.fillMaxSize()) {
                repeat(count) { i ->
                    val on = i == shown
                    val content = when {
                        !on -> colors.onSurface
                        backdrop == null -> colors.onSecondaryContainer
                        else -> colors.primary
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .selectable(i == selected, interactionSource = null, indication = null, role = Role.Tab) { onSelect(i) },
                        contentAlignment = Alignment.Center,
                    ) {
                        CompositionLocalProvider(LocalContentColor provides content) { item(i, on) }
                    }
                }
            }
        }
    }
}
