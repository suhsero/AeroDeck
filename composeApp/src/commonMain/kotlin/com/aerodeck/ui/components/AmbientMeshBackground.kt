package com.aerodeck.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.aerodeck.ui.theme.LocalGlassPalette
import com.aerodeck.ui.theme.LocalLightVector
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Animated ambient fluid mesh canvas serving as the living backdrop beneath all Liquid Glass surfaces.
 */
@Composable
fun AmbientMeshBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val palette = LocalGlassPalette.current
    val light = LocalLightVector.current
    val transition = rememberInfiniteTransition(label = "ambientMesh")

    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = 18_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
        label = "meshPhase",
    )

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            drawRect(
                brush =
                    Brush.verticalGradient(
                        colors = listOf(palette.backgroundBase, palette.backgroundDeep, palette.backgroundBase),
                    ),
            )

            val parallaxX = light.x * w * 0.06f
            val parallaxY = light.y * h * 0.06f

            val orbs =
                listOf(
                    Triple(
                        Offset(
                            x = w * (0.22f + 0.12f * cos(phase)) + parallaxX,
                            y = h * (0.24f + 0.10f * sin(phase)) + parallaxY,
                        ),
                        palette.orbCyan.copy(alpha = if (palette.isDark) 0.28f else 0.32f),
                        maxOf(w, h) * 0.56f,
                    ),
                    Triple(
                        Offset(
                            x = w * (0.78f + 0.10f * sin(phase * 0.8f)) - parallaxX * 0.7f,
                            y = h * (0.28f + 0.12f * cos(phase * 0.9f)) + parallaxY * 0.5f,
                        ),
                        palette.orbIndigo.copy(alpha = if (palette.isDark) 0.30f else 0.28f),
                        maxOf(w, h) * 0.60f,
                    ),
                    Triple(
                        Offset(
                            x = w * (0.65f + 0.14f * cos(phase * 1.1f + 1.4f)) + parallaxX * 0.5f,
                            y = h * (0.78f + 0.09f * sin(phase * 0.7f + 0.8f)) - parallaxY * 0.8f,
                        ),
                        palette.orbViolet.copy(alpha = if (palette.isDark) 0.24f else 0.24f),
                        maxOf(w, h) * 0.54f,
                    ),
                    Triple(
                        Offset(
                            x = w * (0.20f + 0.11f * sin(phase * 0.6f + 2.2f)) - parallaxX * 0.4f,
                            y = h * (0.80f + 0.08f * cos(phase * 0.9f + 1.1f)) - parallaxY * 0.5f,
                        ),
                        palette.orbEmerald.copy(alpha = if (palette.isDark) 0.16f else 0.20f),
                        maxOf(w, h) * 0.48f,
                    ),
                )

            orbs.forEach { (center, color, radius) ->
                drawCircle(
                    brush =
                        Brush.radialGradient(
                            colors = listOf(color, Color.Transparent),
                            center = center,
                            radius = radius,
                        ),
                    radius = radius,
                    center = center,
                )
            }
        }
        content()
    }
}
