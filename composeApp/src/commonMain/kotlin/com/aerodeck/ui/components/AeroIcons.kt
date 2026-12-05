package com.aerodeck.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.aerodeck.domain.DeckIconId

/**
 * Curated 24dp vector icon library shared in `commonMain` without heavyweight icon packs.
 */
object AeroIcons {
    private val cache = mutableMapOf<DeckIconId, ImageVector>()

    fun forId(id: DeckIconId): ImageVector = cache.getOrPut(id) { buildIcon(id) }

    private fun buildIcon(id: DeckIconId): ImageVector =
        when (id) {
            DeckIconId.TERMINAL ->
                strokeIcon("Terminal") {
                    roundRect(3f, 4f, 21f, 20f, 3f)
                    moveTo(7f, 10f)
                    lineTo(10.5f, 13f)
                    lineTo(7f, 16f)
                    moveTo(12.5f, 16f)
                    lineTo(17f, 16f)
                }

            DeckIconId.CODE ->
                strokeIcon("Code") {
                    moveTo(8.5f, 7.5f)
                    lineTo(4f, 12f)
                    lineTo(8.5f, 16.5f)
                    moveTo(15.5f, 7.5f)
                    lineTo(20f, 12f)
                    lineTo(15.5f, 16.5f)
                    moveTo(13.5f, 6f)
                    lineTo(10.5f, 18f)
                }

            DeckIconId.PLAY_PAUSE ->
                strokeIcon("PlayPause") {
                    moveTo(4.5f, 6.5f)
                    lineTo(12f, 12f)
                    lineTo(4.5f, 17.5f)
                    close()
                    moveTo(15f, 7f)
                    lineTo(15f, 17f)
                    moveTo(19f, 7f)
                    lineTo(19f, 17f)
                }

            DeckIconId.NEXT_TRACK ->
                strokeIcon("NextTrack") {
                    moveTo(5f, 6.5f)
                    lineTo(13.5f, 12f)
                    lineTo(5f, 17.5f)
                    close()
                    moveTo(17.5f, 6.5f)
                    lineTo(17.5f, 17.5f)
                }

            DeckIconId.PREV_TRACK ->
                strokeIcon("PrevTrack") {
                    moveTo(19f, 6.5f)
                    lineTo(10.5f, 12f)
                    lineTo(19f, 17.5f)
                    close()
                    moveTo(6.5f, 6.5f)
                    lineTo(6.5f, 17.5f)
                }

            DeckIconId.VOLUME_UP ->
                strokeIcon("VolumeUp") {
                    moveTo(4f, 9.5f)
                    lineTo(8f, 9.5f)
                    lineTo(13f, 5.5f)
                    lineTo(13f, 18.5f)
                    lineTo(8f, 14.5f)
                    lineTo(4f, 14.5f)
                    close()
                    moveTo(16.5f, 9f)
                    curveTo(18f, 10.5f, 18f, 13.5f, 16.5f, 15f)
                    moveTo(19f, 6.5f)
                    curveTo(21.5f, 9.5f, 21.5f, 14.5f, 19f, 17.5f)
                }

            DeckIconId.VOLUME_DOWN ->
                strokeIcon("VolumeDown") {
                    moveTo(4f, 9.5f)
                    lineTo(8f, 9.5f)
                    lineTo(13f, 5.5f)
                    lineTo(13f, 18.5f)
                    lineTo(8f, 14.5f)
                    lineTo(4f, 14.5f)
                    close()
                    moveTo(16.5f, 9.5f)
                    curveTo(18f, 11f, 18f, 13f, 16.5f, 14.5f)
                }

            DeckIconId.VOLUME_MUTE ->
                strokeIcon("VolumeMute") {
                    moveTo(4f, 9.5f)
                    lineTo(8f, 9.5f)
                    lineTo(13f, 5.5f)
                    lineTo(13f, 18.5f)
                    lineTo(8f, 14.5f)
                    lineTo(4f, 14.5f)
                    close()
                    moveTo(16.5f, 9f)
                    lineTo(21f, 15f)
                    moveTo(21f, 9f)
                    lineTo(16.5f, 15f)
                }

            DeckIconId.COPY ->
                strokeIcon("Copy") {
                    roundRect(9f, 9f, 20f, 20f, 2f)
                    moveTo(5f, 15f)
                    lineTo(4f, 15f)
                    lineTo(4f, 4f)
                    lineTo(15f, 4f)
                    lineTo(15f, 5f)
                }

            DeckIconId.PASTE ->
                strokeIcon("Paste") {
                    roundRect(5f, 5f, 19f, 21f, 2f)
                    roundRect(9f, 3f, 15f, 7f, 1f)
                    moveTo(9f, 12f)
                    lineTo(15f, 12f)
                    moveTo(9f, 16f)
                    lineTo(14f, 16f)
                }

            DeckIconId.SEARCH ->
                strokeIcon("Search") {
                    circle(10.5f, 10.5f, 6f)
                    moveTo(15f, 15f)
                    lineTo(20f, 20f)
                }

            DeckIconId.BUG ->
                strokeIcon("Bug") {
                    roundRect(7.5f, 7f, 16.5f, 19f, 4f)
                    moveTo(9f, 7f)
                    lineTo(7.5f, 4.5f)
                    moveTo(15f, 7f)
                    lineTo(16.5f, 4.5f)
                    moveTo(4f, 12f)
                    lineTo(7.5f, 12f)
                    moveTo(16.5f, 12f)
                    lineTo(20f, 12f)
                    moveTo(4.5f, 16.5f)
                    lineTo(7.5f, 15.5f)
                    moveTo(19.5f, 16.5f)
                    lineTo(16.5f, 15.5f)
                }

            DeckIconId.ROCKET ->
                strokeIcon("Rocket") {
                    moveTo(12f, 3f)
                    curveTo(16f, 6f, 17f, 10f, 15f, 15f)
                    lineTo(9f, 15f)
                    curveTo(7f, 10f, 8f, 6f, 12f, 3f)
                    moveTo(9f, 13f)
                    lineTo(5.5f, 16f)
                    lineTo(8.5f, 16.5f)
                    moveTo(15f, 13f)
                    lineTo(18.5f, 16f)
                    lineTo(15.5f, 16.5f)
                    moveTo(10.5f, 18f)
                    lineTo(12f, 21f)
                    lineTo(13.5f, 18f)
                }

            DeckIconId.FOLDER ->
                strokeIcon("Folder") {
                    moveTo(3f, 6f)
                    lineTo(9.5f, 6f)
                    lineTo(11.5f, 8.5f)
                    lineTo(21f, 8.5f)
                    lineTo(21f, 19f)
                    lineTo(3f, 19f)
                    close()
                }

            DeckIconId.GLOBE ->
                strokeIcon("Globe") {
                    circle(12f, 12f, 8.5f)
                    moveTo(3.5f, 12f)
                    lineTo(20.5f, 12f)
                    moveTo(12f, 3.5f)
                    curveTo(15f, 7.5f, 15f, 16.5f, 12f, 20.5f)
                    moveTo(12f, 3.5f)
                    curveTo(9f, 7.5f, 9f, 16.5f, 12f, 20.5f)
                }

            DeckIconId.LOCK ->
                strokeIcon("Lock") {
                    roundRect(5f, 10.5f, 19f, 20f, 2.5f)
                    moveTo(8f, 10.5f)
                    lineTo(8f, 7.5f)
                    curveTo(8f, 4.8f, 16f, 4.8f, 16f, 7.5f)
                    lineTo(16f, 10.5f)
                }

            DeckIconId.WINDOW ->
                strokeIcon("Window") {
                    roundRect(3f, 4.5f, 21f, 19.5f, 2.5f)
                    moveTo(3f, 9f)
                    lineTo(21f, 9f)
                    moveTo(7f, 6.8f)
                    lineTo(7.2f, 6.8f)
                    moveTo(10f, 6.8f)
                    lineTo(10.2f, 6.8f)
                }

            DeckIconId.LAYERS ->
                strokeIcon("Layers") {
                    moveTo(12f, 3.5f)
                    lineTo(20.5f, 8f)
                    lineTo(12f, 12.5f)
                    lineTo(3.5f, 8f)
                    close()
                    moveTo(3.5f, 12.5f)
                    lineTo(12f, 17f)
                    lineTo(20.5f, 12.5f)
                    moveTo(3.5f, 16.5f)
                    lineTo(12f, 21f)
                    lineTo(20.5f, 16.5f)
                }

            DeckIconId.MIC ->
                strokeIcon("Mic") {
                    roundRect(9f, 3.5f, 15f, 13.5f, 3f)
                    moveTo(6f, 11.5f)
                    curveTo(6f, 16f, 18f, 16f, 18f, 11.5f)
                    moveTo(12f, 16.5f)
                    lineTo(12f, 20.5f)
                    moveTo(9f, 20.5f)
                    lineTo(15f, 20.5f)
                }

            DeckIconId.CAMERA ->
                strokeIcon("Camera") {
                    roundRect(3f, 6.5f, 21f, 19.5f, 2.5f)
                    moveTo(8f, 6.5f)
                    lineTo(9.5f, 4f)
                    lineTo(14.5f, 4f)
                    lineTo(16f, 6.5f)
                    circle(12f, 13f, 3.2f)
                }

            DeckIconId.SPARKLES ->
                strokeIcon("Sparkles") {
                    moveTo(12f, 3f)
                    lineTo(13.8f, 8.2f)
                    lineTo(19f, 10f)
                    lineTo(13.8f, 11.8f)
                    lineTo(12f, 17f)
                    lineTo(10.2f, 11.8f)
                    lineTo(5f, 10f)
                    lineTo(10.2f, 8.2f)
                    close()
                    moveTo(18f, 15.5f)
                    lineTo(18.8f, 17.7f)
                    lineTo(21f, 18.5f)
                    lineTo(18.8f, 19.3f)
                    lineTo(18f, 21.5f)
                    lineTo(17.2f, 19.3f)
                    lineTo(15f, 18.5f)
                    lineTo(17.2f, 17.7f)
                    close()
                }

            DeckIconId.BOLT ->
                strokeIcon("Bolt") {
                    moveTo(13f, 2.5f)
                    lineTo(5.5f, 13.5f)
                    lineTo(11.5f, 13.5f)
                    lineTo(10.5f, 21.5f)
                    lineTo(18.5f, 10.5f)
                    lineTo(12.5f, 10.5f)
                    close()
                }

            DeckIconId.CPU ->
                strokeIcon("Cpu") {
                    roundRect(6.5f, 6.5f, 17.5f, 17.5f, 2f)
                    roundRect(9.5f, 9.5f, 14.5f, 14.5f, 1f)
                    moveTo(9.5f, 3.5f)
                    lineTo(9.5f, 6.5f)
                    moveTo(14.5f, 3.5f)
                    lineTo(14.5f, 6.5f)
                    moveTo(9.5f, 17.5f)
                    lineTo(9.5f, 20.5f)
                    moveTo(14.5f, 17.5f)
                    lineTo(14.5f, 20.5f)
                    moveTo(3.5f, 9.5f)
                    lineTo(6.5f, 9.5f)
                    moveTo(3.5f, 14.5f)
                    lineTo(6.5f, 14.5f)
                    moveTo(17.5f, 9.5f)
                    lineTo(20.5f, 9.5f)
                    moveTo(17.5f, 14.5f)
                    lineTo(20.5f, 14.5f)
                }

            DeckIconId.REFRESH ->
                strokeIcon("Refresh") {
                    moveTo(19.5f, 8f)
                    curveTo(17.5f, 4.5f, 12f, 3.5f, 8f, 5.5f)
                    curveTo(4.5f, 7.5f, 3.5f, 12.5f, 6f, 16.5f)
                    moveTo(19.5f, 4f)
                    lineTo(19.5f, 8.5f)
                    lineTo(15f, 8.5f)
                    moveTo(4.5f, 16f)
                    curveTo(6.5f, 19.5f, 12f, 20.5f, 16f, 18.5f)
                    curveTo(19f, 17f, 20f, 13.5f, 19.5f, 11.5f)
                }

            DeckIconId.SETTINGS ->
                strokeIcon("Settings") {
                    circle(12f, 12f, 3.2f)
                    circle(12f, 12f, 7.8f)
                    moveTo(12f, 2.5f)
                    lineTo(12f, 4.2f)
                    moveTo(12f, 19.8f)
                    lineTo(12f, 21.5f)
                    moveTo(2.5f, 12f)
                    lineTo(4.2f, 12f)
                    moveTo(19.8f, 12f)
                    lineTo(21.5f, 12f)
                }

            DeckIconId.PLUS ->
                strokeIcon("Plus") {
                    moveTo(12f, 5f)
                    lineTo(12f, 19f)
                    moveTo(5f, 12f)
                    lineTo(19f, 12f)
                }

            DeckIconId.CHECK ->
                strokeIcon("Check") {
                    moveTo(4.5f, 12.5f)
                    lineTo(9.5f, 17.5f)
                    lineTo(19.5f, 6.5f)
                }

            DeckIconId.WARNING ->
                strokeIcon("Warning") {
                    moveTo(12f, 3.5f)
                    lineTo(21f, 19.5f)
                    lineTo(3f, 19.5f)
                    close()
                    moveTo(12f, 9.5f)
                    lineTo(12f, 14f)
                    moveTo(12f, 16.8f)
                    lineTo(12f, 17.2f)
                }

            DeckIconId.CALCULATOR ->
                strokeIcon("Calculator") {
                    roundRect(5f, 3.5f, 19f, 20.5f, 2f)
                    roundRect(8f, 6.5f, 16f, 9.5f, 0.5f)
                    moveTo(8.5f, 13f)
                    lineTo(9.5f, 13f)
                    moveTo(12f, 13f)
                    lineTo(13f, 13f)
                    moveTo(15f, 13f)
                    lineTo(16f, 13f)
                    moveTo(8.5f, 16.8f)
                    lineTo(9.5f, 16.8f)
                    moveTo(12f, 16.8f)
                    lineTo(13f, 16.8f)
                    moveTo(15f, 16.8f)
                    lineTo(16f, 16.8f)
                }

            DeckIconId.NOTE ->
                strokeIcon("Note") {
                    roundRect(4.5f, 3.5f, 19.5f, 20.5f, 2.5f)
                    moveTo(8.5f, 8.5f)
                    lineTo(15.5f, 8.5f)
                    moveTo(8.5f, 12.5f)
                    lineTo(15.5f, 12.5f)
                    moveTo(8.5f, 16.5f)
                    lineTo(13f, 16.5f)
                }

            DeckIconId.SHARE ->
                strokeIcon("Share") {
                    circle(17.5f, 6f, 2.5f)
                    circle(6.5f, 12f, 2.5f)
                    circle(17.5f, 18f, 2.5f)
                    moveTo(8.8f, 10.8f)
                    lineTo(15.2f, 7.2f)
                    moveTo(8.8f, 13.2f)
                    lineTo(15.2f, 16.8f)
                }

            DeckIconId.ARROW_BACK ->
                strokeIcon("ArrowBack") {
                    moveTo(19f, 12f)
                    lineTo(5.5f, 12f)
                    moveTo(11f, 6.5f)
                    lineTo(5.5f, 12f)
                    lineTo(11f, 17.5f)
                }
        }

    private fun strokeIcon(
        name: String,
        block: PathBuilder.() -> Unit,
    ): ImageVector =
        ImageVector
            .Builder(
                name = name,
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).apply {
                path(
                    fill = null,
                    fillAlpha = 1f,
                    stroke = SolidColor(Color.White),
                    strokeAlpha = 1f,
                    strokeLineWidth = 1.9f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                    pathFillType = PathFillType.NonZero,
                    pathBuilder = block,
                )
            }.build()

    private fun PathBuilder.roundRect(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        r: Float,
    ) {
        moveTo(left + r, top)
        lineTo(right - r, top)
        curveTo(right, top, right, top, right, top + r)
        lineTo(right, bottom - r)
        curveTo(right, bottom, right, bottom, right - r, bottom)
        lineTo(left + r, bottom)
        curveTo(left, bottom, left, bottom, left, bottom - r)
        lineTo(left, top + r)
        curveTo(left, top, left, top, left + r, top)
        close()
    }

    private fun PathBuilder.circle(
        cx: Float,
        cy: Float,
        r: Float,
    ) {
        val k = r * 0.5522848f
        moveTo(cx, cy - r)
        curveTo(cx + k, cy - r, cx + r, cy - k, cx + r, cy)
        curveTo(cx + r, cy + k, cx + k, cy + r, cx, cy + r)
        curveTo(cx - k, cy + r, cx - r, cy + k, cx - r, cy)
        curveTo(cx - r, cy - k, cx - k, cy - r, cx, cy - r)
        close()
    }
}
