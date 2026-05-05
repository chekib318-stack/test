package com.examguard.app.presentation.magnetic.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import com.examguard.app.presentation.theme.GridLine
import com.examguard.app.presentation.theme.NeonBlue
import kotlin.math.max
import kotlin.math.min

/**
 * Real-time magnetometer waveform.
 * Shows |B| (µT) over the recent ~2 seconds, auto-scaling vertically around
 * the visible range. Unlike the radar, this is a Cartesian time-series view —
 * so the visual identity stays distinct.
 */
@Composable
fun MagneticWaveform(
    samples: List<Float>,
    baseline: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Grid
        for (i in 1..3) {
            val y = h * i / 4f
            drawLine(
                color = GridLine,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1f
            )
        }
        for (i in 1..5) {
            val x = w * i / 6f
            drawLine(
                color = GridLine.copy(alpha = 0.5f),
                start = Offset(x, 0f),
                end = Offset(x, h),
                strokeWidth = 1f
            )
        }

        if (samples.size < 2) return@Canvas

        // Auto-scale around baseline ±range
        val visibleRange = max(
            5f,
            samples.maxOrNull()!! - samples.minOrNull()!!
        ) * 1.2f

        val midY = h / 2f
        val pxPerUnit = (h * 0.45f) / max(visibleRange / 2f, 0.5f)

        // Baseline line
        drawLine(
            color = NeonBlue.copy(alpha = 0.4f),
            start = Offset(0f, midY),
            end = Offset(w, midY),
            strokeWidth = 1.5f
        )

        // Waveform
        val path = Path()
        val stepX = w / (samples.size - 1).toFloat()
        samples.forEachIndexed { i, v ->
            val deviation = v - baseline
            val y = midY - deviation * pxPerUnit
            val cy = y.coerceIn(2f, h - 2f)
            if (i == 0) path.moveTo(0f, cy)
            else        path.lineTo(i * stepX, cy)
        }

        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                colors = listOf(NeonBlue.copy(alpha = 0.3f), NeonBlue, NeonBlue.copy(alpha = 0.3f))
            ),
            style = Stroke(width = 2.5f)
        )

        // Glow pass (fatter, lower alpha)
        drawPath(
            path = path,
            color = NeonBlue.copy(alpha = 0.25f),
            style = Stroke(width = 7f)
        )
    }
}
