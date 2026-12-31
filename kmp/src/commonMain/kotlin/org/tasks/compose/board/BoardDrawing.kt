package org.tasks.compose.board

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.random.Random

internal fun DrawScope.drawMarkerLines(geometry: BoardGeometry, marker: Color) {
    val width = geometry.markerWidth
    val inset = 8.dp.toPx()
    drawMarkerStroke(geometry.underlineStroke, marker, width)
    for (i in 1 until COLUMNS.size) {
        val x = geometry.columnX(i)
        drawMarkerStroke(
            markerPoints(
                start = Offset(x + (i - 2) * 2.dp.toPx(), geometry.headerTop - inset),
                end = Offset(x + i * 3.dp.toPx(), geometry.height - geometry.padding + inset),
                seed = 17 * i,
            ),
            marker,
            width,
        )
    }
}

internal fun Density.markerPoints(start: Offset, end: Offset, seed: Int): List<Offset> {
    val random = Random(seed)
    val delta = end - start
    val length = delta.getDistance()
    if (length <= 0f) return emptyList()
    val direction = delta / length
    val normal = Offset(-direction.y, direction.x)
    val count = max(2, (length / 32.dp.toPx()).toInt())
    val wobble = 1.3.dp.toPx()
    var drift = 0f
    return (0..count).map { i ->
        if (i > 0) {
            drift = drift * 0.55f + (random.nextFloat() * 2 - 1) * wobble
        }
        start + direction * (length * i / count) + normal * drift
    }
}

internal fun Path.smoothTo(points: List<Offset>) {
    moveTo(points[0].x, points[0].y)
    for (i in 1 until points.size) {
        val mid = (points[i - 1] + points[i]) / 2f
        quadraticTo(points[i - 1].x, points[i - 1].y, mid.x, mid.y)
    }
    lineTo(points.last().x, points.last().y)
}

private fun DrawScope.drawMarkerStroke(points: List<Offset>, color: Color, width: Float) {
    if (points.isEmpty()) return
    drawPath(
        Path().apply { smoothTo(points) },
        color,
        style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

internal data class BoardPalette(
    val board: Color,
    val marker: Color,
)

@Composable
internal fun boardPalette(): BoardPalette {
    val colors = MaterialTheme.colorScheme
    return BoardPalette(
        board = colors.surfaceContainerLow,
        marker = colors.onSurface.copy(alpha = 0.85f),
    )
}
