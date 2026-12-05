package com.aerodeck.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aerodeck.domain.DeckTile
import com.aerodeck.domain.summaryLabel
import com.aerodeck.network.AckFlash
import com.aerodeck.ui.theme.LocalGlassPalette
import com.aerodeck.ui.theme.LocalLightVector
import com.aerodeck.ui.theme.toColor

/**
 * Multi-layered translucent Liquid Glass container with tilt/cursor-reactive refractive border.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    accentColor: Color? = null,
    contentPadding: Dp = 18.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalGlassPalette.current
    val light = LocalLightVector.current
    val shape = RoundedCornerShape(cornerRadius)
    val resolvedAccent = accentColor ?: palette.accentPrimary

    Box(
        modifier =
            modifier
                .clip(shape)
                .background(
                    brush =
                        Brush.linearGradient(
                            colors =
                                listOf(
                                    palette.glassFillTop,
                                    palette.glassFillBottom,
                                ),
                        ),
                ).drawBehind {
                    val specCenter =
                        Offset(
                            x = size.width * (0.5f + light.x * 0.42f),
                            y = size.height * (0.35f + light.y * 0.42f),
                        )
                    drawCircle(
                        brush =
                            Brush.radialGradient(
                                colors =
                                    listOf(
                                        resolvedAccent.copy(alpha = if (palette.isDark) 0.14f else 0.16f),
                                        Color.Transparent,
                                    ),
                                center = specCenter,
                                radius = maxOf(size.width, size.height) * 0.72f,
                            ),
                        center = specCenter,
                        radius = maxOf(size.width, size.height) * 0.72f,
                    )
                }.border(
                    width = 1.15.dp,
                    brush =
                        Brush.linearGradient(
                            colors =
                                listOf(
                                    palette.glassBorderBright,
                                    resolvedAccent.copy(alpha = 0.35f),
                                    palette.glassBorderDim,
                                ),
                            start =
                                Offset(
                                    x = if (light.x >= 0f) 600f else 0f,
                                    y = if (light.y >= 0f) 400f else 0f,
                                ),
                            end =
                                Offset(
                                    x = if (light.x >= 0f) 0f else 600f,
                                    y = if (light.y >= 0f) 0f else 400f,
                                ),
                        ),
                    shape = shape,
                ).padding(contentPadding),
        content = content,
    )
}

/**
 * Interactive Liquid Glass macro deck tile featuring spring tactile compression,
 * touch liquid ripple, tilt/cursor specular sheen, and luminous ACK border pulse.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LiquidGlassTile(
    tile: DeckTile,
    editMode: Boolean,
    ackFlash: AckFlash?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalGlassPalette.current
    val light = LocalLightVector.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val accent = tile.accent.toColor(palette.isDark)
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec =
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium,
            ),
        label = "tileScale",
    )

    var touchOrigin by remember { mutableStateOf(Offset.Zero) }
    val rippleProgress = remember { Animatable(0f) }

    LaunchedEffect(isPressed) {
        if (isPressed) {
            rippleProgress.snapTo(0f)
            rippleProgress.animateTo(1f, animationSpec = tween(durationMillis = 420))
        }
    }

    val isAckTarget = ackFlash != null && ackFlash.tileId == tile.id
    val ackPulseAlpha by animateFloatAsState(
        targetValue = if (isAckTarget) 1f else 0f,
        animationSpec = tween(durationMillis = if (isAckTarget) 140 else 450),
        label = "ackPulse",
    )
    val ackColor by animateColorAsState(
        targetValue =
            when {
                isAckTarget && ackFlash.success -> palette.success
                isAckTarget && !ackFlash.success -> palette.danger
                else -> accent
            },
        label = "ackColor",
    )

    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier =
            modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.clip(shape)
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val pos = event.changes.firstOrNull()?.position
                            if (pos != null) touchOrigin = pos
                        }
                    }
                }.background(
                    brush =
                        Brush.linearGradient(
                            colors =
                                listOf(
                                    accent.copy(alpha = if (palette.isDark) 0.22f else 0.18f),
                                    palette.glassFillTop,
                                    palette.glassFillBottom,
                                ),
                        ),
                ).drawBehind {
                    // Specular highlight driven by Android tilt sensor or Desktop pointer position.
                    val lightCenter =
                        Offset(
                            x = size.width * (0.5f + light.x * 0.45f),
                            y = size.height * (0.35f + light.y * 0.45f),
                        )
                    drawCircle(
                        brush =
                            Brush.radialGradient(
                                colors =
                                    listOf(
                                        palette.specularHighlight.copy(alpha = if (palette.isDark) 0.22f else 0.45f),
                                        Color.Transparent,
                                    ),
                                center = lightCenter,
                                radius = maxOf(size.width, size.height) * 0.65f,
                            ),
                        center = lightCenter,
                        radius = maxOf(size.width, size.height) * 0.65f,
                    )

                    // Soft liquid touch ripple.
                    if (rippleProgress.value in 0.01f..0.99f) {
                        val radius = maxOf(size.width, size.height) * (0.2f + rippleProgress.value * 0.9f)
                        val origin = if (touchOrigin == Offset.Zero) center else touchOrigin
                        drawCircle(
                            brush =
                                Brush.radialGradient(
                                    colors =
                                        listOf(
                                            accent.copy(alpha = (1f - rippleProgress.value) * 0.35f),
                                            Color.Transparent,
                                        ),
                                    center = origin,
                                    radius = radius,
                                ),
                            center = origin,
                            radius = radius,
                        )
                    }

                    // Luminous ACK glow wash when host confirms execution.
                    if (ackPulseAlpha > 0.01f) {
                        drawRect(color = ackColor.copy(alpha = ackPulseAlpha * 0.16f))
                    }
                }.border(
                    width = if (ackPulseAlpha > 0.1f) 2.2.dp else 1.25.dp,
                    brush =
                        Brush.linearGradient(
                            colors =
                                listOf(
                                    if (ackPulseAlpha > 0.1f) {
                                        ackColor.copy(alpha = 0.95f)
                                    } else {
                                        palette.glassBorderBright
                                    },
                                    accent.copy(alpha = if (palette.isDark) 0.55f else 0.65f),
                                    if (ackPulseAlpha > 0.1f) {
                                        ackColor.copy(alpha = 0.75f)
                                    } else {
                                        palette.glassBorderDim
                                    },
                                ),
                        ),
                    shape = shape,
                ).combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                    onLongClick = onLongClick,
                ).padding(16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accent.copy(alpha = if (palette.isDark) 0.22f else 0.18f))
                            .border(
                                width = 1.dp,
                                color = accent.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(14.dp),
                            ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AeroIcons.forId(tile.iconId),
                        contentDescription = tile.label,
                        tint = if (palette.isDark) Color.White else accent,
                        modifier = Modifier.size(21.dp),
                    )
                }

                if (editMode) {
                    Box(
                        modifier =
                            Modifier
                                .clip(CircleShape)
                                .background(palette.accentPrimary.copy(alpha = 0.24f))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = "EDIT",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                } else if (isAckTarget) {
                    Box(
                        modifier =
                            Modifier
                                .clip(CircleShape)
                                .background(ackColor.copy(alpha = 0.24f))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = "${ackFlash.latencyMs}ms",
                            style = MaterialTheme.typography.labelSmall,
                            color = ackColor,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            Column {
                Text(
                    text = tile.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = tile.subtitle.ifBlank { tile.action.summaryLabel() },
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Compact Liquid Glass pill button for navigation, profile tabs, and quick actions.
 */
@Composable
fun LiquidGlassPill(
    label: String,
    selected: Boolean = false,
    accentColor: Color? = null,
    icon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalGlassPalette.current
    val resolvedAccent = accentColor ?: palette.accentPrimary
    val shape = RoundedCornerShape(50)

    Row(
        modifier =
            modifier
                .clip(shape)
                .background(
                    if (selected) {
                        resolvedAccent.copy(alpha = if (palette.isDark) 0.30f else 0.22f)
                    } else {
                        palette.glassFillTop
                    },
                ).border(
                    width = if (selected) 1.4.dp else 1.dp,
                    color = if (selected) resolvedAccent else palette.glassBorderDim,
                    shape = shape,
                ).clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            icon()
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = palette.textPrimary,
            maxLines = 1,
        )
    }
}
