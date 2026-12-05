package com.aerodeck.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aerodeck.domain.DeckIconId
import com.aerodeck.domain.GlassThemeMode
import com.aerodeck.network.AckFlash
import com.aerodeck.network.ConnectionState
import com.aerodeck.network.DeckPacket
import com.aerodeck.ui.theme.LocalGlassPalette
import kotlin.math.roundToInt

/**
 * Top Liquid Glass telemetry bar displaying animated CPU/RAM radial gauges,
 * a live WebSocket RTT sparkline, ACK status, and deck utility toggles.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TelemetryBar(
    connectionState: ConnectionState,
    telemetry: DeckPacket.TelemetryUpdate?,
    rttHistoryMs: List<Long>,
    latestAck: AckFlash?,
    editMode: Boolean,
    themeMode: GlassThemeMode,
    onToggleEditMode: () -> Unit,
    onOpenJsonTools: () -> Unit,
    onToggleTheme: () -> Unit,
    onDisconnectOrBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalGlassPalette.current

    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        contentPadding = 14.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    val statusColor =
                        when (connectionState) {
                            is ConnectionState.Connected ->
                                if (connectionState.simulated) palette.warning else palette.success
                            is ConnectionState.Connecting,
                            is ConnectionState.Authenticating,
                            is ConnectionState.Reconnecting,
                            -> palette.warning
                            is ConnectionState.Error -> palette.danger
                            ConnectionState.Disconnected -> palette.textMuted
                        }
                    Box(
                        modifier =
                            Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(statusColor),
                    )
                    Column {
                        Text(
                            text =
                                when (connectionState) {
                                    is ConnectionState.Connected ->
                                        if (connectionState.simulated) {
                                            "Simulated Host"
                                        } else {
                                            connectionState.hostName
                                        }
                                    is ConnectionState.Connecting -> "Connecting..."
                                    is ConnectionState.Authenticating -> "Authenticating..."
                                    is ConnectionState.Reconnecting ->
                                        "Reconnecting (#${connectionState.attempt})..."
                                    is ConnectionState.Error -> "Auth / Link Error"
                                    ConnectionState.Disconnected -> "Offline"
                                },
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text =
                                latestAck?.let {
                                    "${it.message} (${it.latencyMs}ms)"
                                } ?: telemetry?.osName ?: "Waiting for telemetry",
                            style = MaterialTheme.typography.labelSmall,
                            color =
                                if (latestAck != null) {
                                    if (latestAck.success) palette.success else palette.danger
                                } else {
                                    palette.textMuted
                                },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LiquidGlassPill(
                        label = if (editMode) "Done" else "Edit",
                        selected = editMode,
                        onClick = onToggleEditMode,
                    )
                    LiquidGlassPill(
                        label = "JSON",
                        onClick = onOpenJsonTools,
                    )
                    LiquidGlassPill(
                        label = if (themeMode == GlassThemeMode.DARK_GLASS) "Light" else "Dark",
                        onClick = onToggleTheme,
                    )
                    LiquidGlassPill(
                        label = "Leave",
                        accentColor = palette.danger,
                        icon = {
                            Icon(
                                imageVector = AeroIcons.forId(DeckIconId.ARROW_BACK),
                                contentDescription = "Leave deck",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(14.dp),
                            )
                        },
                        onClick = onDisconnectOrBack,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TelemetryArcGauge(
                    label = "CPU",
                    percent = telemetry?.cpuPercent ?: 0f,
                    accentColor = palette.accentPrimary,
                )
                TelemetryArcGauge(
                    label = "RAM",
                    percent = telemetry?.ramPercent ?: 0f,
                    accentColor = palette.accentSecondary,
                    detail =
                        telemetry?.let {
                            "${formatTenths(it.ramUsedGb)}/${formatTenths(it.ramTotalGb)}G"
                        },
                )
                RttSparklineWidget(
                    samples = rttHistoryMs,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/**
 * Animated radial arc gauge rendered on Compose [Canvas] for host CPU and RAM utilization.
 */
@Composable
fun TelemetryArcGauge(
    label: String,
    percent: Float,
    accentColor: Color,
    detail: String? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalGlassPalette.current
    val animatedPercent by animateFloatAsState(
        targetValue = percent.coerceIn(0f, 100f),
        animationSpec = tween(durationMillis = 550),
        label = "gaugePercent",
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier.size(46.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(46.dp)) {
                val strokeWidth = 5.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                drawArc(
                    color = palette.glassBorderDim,
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )

                drawArc(
                    brush =
                        Brush.sweepGradient(
                            colors = listOf(accentColor, palette.accentSecondary, accentColor),
                        ),
                    startAngle = 135f,
                    sweepAngle = (animatedPercent / 100f) * 270f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }
            Text(
                text = "${animatedPercent.roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
            )
        }

        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary,
                fontWeight = FontWeight.SemiBold,
            )
            if (detail != null) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                )
            }
        }
    }
}

/**
 * Compact live WebSocket RTT sparkline graph rendered with a luminous gradient fill.
 */
@Composable
fun RttSparklineWidget(
    samples: List<Long>,
    modifier: Modifier = Modifier,
) {
    val palette = LocalGlassPalette.current
    val latest = samples.lastOrNull()

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "LINK RTT",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
            )
            Text(
                text = if (latest != null) "$latest ms" else "-- ms",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = palette.success,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(26.dp),
        ) {
            if (samples.size < 2) {
                drawLine(
                    color = palette.glassBorderDim,
                    start = Offset(0f, size.height * 0.6f),
                    end = Offset(size.width, size.height * 0.6f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                return@Canvas
            }
            val maxVal = (samples.maxOrNull() ?: 20L).coerceAtLeast(15L).toFloat()
            val minVal = 0f
            val stepX = size.width / (samples.size - 1).coerceAtLeast(1)

            val strokePath = Path()
            val fillPath = Path()
            samples.forEachIndexed { idx, value ->
                val x = idx * stepX
                val normalized = ((value - minVal) / (maxVal - minVal)).coerceIn(0f, 1f)
                val y = size.height - (normalized * size.height * 0.85f) - size.height * 0.08f
                if (idx == 0) {
                    strokePath.moveTo(x, y)
                    fillPath.moveTo(x, size.height)
                    fillPath.lineTo(x, y)
                } else {
                    strokePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo(size.width, size.height)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush =
                    Brush.verticalGradient(
                        colors =
                            listOf(
                                palette.success.copy(alpha = 0.28f),
                                Color.Transparent,
                            ),
                    ),
            )
            drawPath(
                path = strokePath,
                color = palette.success,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
            )
        }
    }
}

private fun formatTenths(value: Float): String {
    val tenths = (value * 10f).roundToInt()
    val whole = tenths / 10
    val frac = kotlin.math.abs(tenths % 10)
    return "$whole.$frac"
}
