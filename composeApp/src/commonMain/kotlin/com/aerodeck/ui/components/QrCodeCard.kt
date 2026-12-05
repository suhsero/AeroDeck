package com.aerodeck.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aerodeck.domain.QrCodeMatrix
import com.aerodeck.ui.theme.LocalGlassPalette

/**
 * Pure Compose Canvas QR code renderer inside a Liquid Glass card for instant mobile pairing.
 */
@Composable
fun QrCodeCard(
    payloadUri: String,
    caption: String,
    size: Dp = 156.dp,
    modifier: Modifier = Modifier,
) {
    val palette = LocalGlassPalette.current
    val matrix = remember(payloadUri) { QrCodeMatrix.encode(payloadUri) }

    LiquidGlassCard(
        modifier = modifier,
        cornerRadius = 22.dp,
        contentPadding = 12.dp,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .padding(10.dp),
            ) {
                Canvas(modifier = Modifier.size(size)) {
                    val cellSize = this.size.width / matrix.size.toFloat()
                    for (y in 0 until matrix.size) {
                        for (x in 0 until matrix.size) {
                            if (matrix[x, y]) {
                                drawRect(
                                    color = Color(0xFF0A1124),
                                    topLeft = Offset(x * cellSize, y * cellSize),
                                    size = Size(cellSize + 0.5f, cellSize + 0.5f),
                                )
                            }
                        }
                    }
                }
            }
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}
