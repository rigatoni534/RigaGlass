@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.rigatoni534.rigaglass

import android.graphics.Matrix
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.graphics.shapes.toPath
import kotlin.math.max

/** Soft blobs of the theme's colors: a calm background for glass to bend. */
@Composable
fun GlassBlobs(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Canvas(modifier.fillMaxSize()) {
        val m = max(size.width, size.height)
        val blobs = listOf(
            Triple(Offset(0.12f, 0.10f), 0.55f, colors.primaryContainer),
            Triple(Offset(0.92f, 0.28f), 0.48f, colors.tertiaryContainer),
            Triple(Offset(0.18f, 0.60f), 0.55f, colors.secondaryContainer),
            Triple(Offset(0.88f, 0.82f), 0.50f, colors.primary.copy(alpha = 0.55f)),
            Triple(Offset(0.40f, 0.98f), 0.40f, colors.tertiary.copy(alpha = 0.45f)),
            Triple(Offset(0.60f, 0.45f), 0.25f, colors.inversePrimary.copy(alpha = 0.5f)),
        )
        for ((at, r, c) in blobs) {
            val center = Offset(at.x * size.width, at.y * size.height)
            val radius = r * m
            if (radius > 0f) drawCircle(Brush.radialGradient(listOf(c, c.copy(alpha = 0f)), center, radius), radius, center)
        }
    }
}

/**
 * A still scatter of Material shapes in the theme's colors, and the default [RigaGlass] background.
 * Draws nothing with [GlassStyle.faithful], where apps keep their own plain background.
 */
@Composable
fun GlassShapes(modifier: Modifier = Modifier) {
    if (LocalGlassStyle.current.faithful) return
    val c = MaterialTheme.colorScheme
    val palette = listOf(c.primaryContainer, c.tertiaryContainer, c.secondaryContainer, c.primary, c.tertiary)
    Spacer(
        modifier.fillMaxSize().drawWithCache {
            val u = minOf(size.width, size.height)
            val paths = Spots.map { spot ->
                val px = spot.size * u
                Polygons[spot.shape].toPath().apply {
                    transform(Matrix().apply { setScale(px, px) })
                }.asComposePath()
            }
            onDrawBehind {
                Spots.forEachIndexed { i, spot ->
                    val px = spot.size * u
                    translate(spot.x * size.width - px / 2, spot.y * size.height - px / 2) {
                        rotate(spot.rot, pivot = Offset(px / 2, px / 2)) {
                            drawPath(paths[i], palette[spot.color].copy(alpha = 0.8f))
                        }
                    }
                }
            }
        },
    )
}

private val Polygons by lazy {
    listOf(
        MaterialShapes.Cookie9Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Sunny, MaterialShapes.SoftBurst,
        MaterialShapes.Flower, MaterialShapes.Cookie6Sided, MaterialShapes.Pentagon, MaterialShapes.Puffy,
        MaterialShapes.Cookie4Sided, MaterialShapes.Gem, MaterialShapes.Clover8Leaf,
    )
}

private class Spot(val x: Float, val y: Float, val size: Float, val rot: Float, val shape: Int, val color: Int)

private val Spots = listOf(
    Spot(0.06f, 0.07f, 0.42f, 15f, 0, 0),
    Spot(0.86f, 0.15f, 0.30f, -20f, 2, 3),
    Spot(0.50f, 0.22f, 0.22f, 30f, 8, 4),
    Spot(0.20f, 0.33f, 0.36f, 40f, 4, 1),
    Spot(0.92f, 0.42f, 0.40f, 10f, 1, 2),
    Spot(0.10f, 0.56f, 0.34f, -30f, 5, 4),
    Spot(0.60f, 0.60f, 0.28f, 25f, 9, 0),
    Spot(0.88f, 0.74f, 0.38f, -10f, 3, 1),
    Spot(0.25f, 0.81f, 0.40f, 60f, 6, 3),
    Spot(0.70f, 0.94f, 0.34f, 5f, 10, 2),
    Spot(0.04f, 0.97f, 0.30f, -45f, 7, 0),
)
