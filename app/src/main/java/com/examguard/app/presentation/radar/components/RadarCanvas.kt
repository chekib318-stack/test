package com.examguard.app.presentation.radar.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import com.examguard.app.domain.model.DetectedDevice
import com.examguard.app.domain.model.ProximityZone
import com.examguard.app.presentation.theme.GridLine
import com.examguard.app.presentation.theme.NeonAmber
import com.examguard.app.presentation.theme.NeonGreen
import com.examguard.app.presentation.theme.NeonGreenDim
import com.examguard.app.presentation.theme.NeonRed
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.sin

@Composable
fun RadarCanvas(
    devices: List<DetectedDevice>,
    maxRangeMeters: Double = 10.0,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "radar")

    val sweepAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep"
    )

    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )

    Canvas(modifier = modifier.fillMaxWidth().aspectRatio(1f)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = size.minDimension / 2f * 0.95f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(NeonGreenDim.copy(alpha = 0.35f), Color.Transparent),
                center = Offset(cx, cy),
                radius = maxR
            ),
            radius = maxR,
            center = Offset(cx, cy)
        )

        listOf(1.0, 2.5, 5.0, 10.0).forEach { d ->
            val r = maxR * distanceToNormalizedRadius(d, maxRangeMeters)
            drawCircle(color = GridLine, radius = r, center = Offset(cx, cy), style = Stroke(width = 1.2f))
        }

        drawLine(color = GridLine, start = Offset(cx - maxR, cy), end = Offset(cx + maxR, cy), strokeWidth = 1f)
        drawLine(color = GridLine, start = Offset(cx, cy - maxR), end = Offset(cx, cy + maxR), strokeWidth = 1f)

        val pulseR = maxR * pulse
        drawCircle(
            color = NeonGreen.copy(alpha = (1f - pulse) * 0.5f),
            radius = pulseR,
            center = Offset(cx, cy),
            style = Stroke(width = 2f)
        )

        val sweepRad = Math.toRadians(sweepAngle.toDouble() - 90.0)
        val beamEnd = Offset(
            x = cx + cos(sweepRad).toFloat() * maxR,
            y = cy + sin(sweepRad).toFloat() * maxR
        )
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(NeonGreen.copy(alpha = 0.9f), Color.Transparent),
                start = Offset(cx, cy),
                end = beamEnd
            ),
            start = Offset(cx, cy),
            end = beamEnd,
            strokeWidth = 3f
        )

        for (i in 1..20) {
            val trailOffset = i * 3f
            val trailRad = Math.toRadians(sweepAngle.toDouble() - 90.0 - trailOffset)
            val trailEnd = Offset(
                x = cx + cos(trailRad).toFloat() * maxR,
                y = cy + sin(trailRad).toFloat() * maxR
            )
            drawLine(
                color = NeonGreen.copy(alpha = (1f - i / 20f) * 0.25f),
                start = Offset(cx, cy),
                end = trailEnd,
                strokeWidth = 2f
            )
        }

        devices.forEach { device ->
            val normalizedR = distanceToNormalizedRadius(device.distance, maxRangeMeters)
            val r = maxR * normalizedR
            val rad = Math.toRadians(device.angleDegrees.toDouble() - 90.0)
            val x = cx + cos(rad).toFloat() * r
            val y = cy + sin(rad).toFloat() * r

            val dotColor = when (device.zone) {
                ProximityZone.CRITICAL -> NeonRed
                ProximityZone.CLOSE    -> NeonRed
                ProximityZone.MEDIUM   -> NeonAmber
                ProximityZone.FAR      -> NeonGreen
                ProximityZone.OUT_OF_RANGE -> NeonGreen.copy(alpha = 0.4f)
            }

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(dotColor.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(x, y),
                    radius = 24f
                ),
                radius = 24f,
                center = Offset(x, y)
            )
            drawCircle(color = dotColor, radius = 7f, center = Offset(x, y))
            drawCircle(color = Color.White, radius = 2.5f, center = Offset(x, y))
        }

        drawCircle(color = NeonGreen, radius = 9f, center = Offset(cx, cy))
        drawCircle(color = Color.White, radius = 3f, center = Offset(cx, cy))
    }
}

private fun distanceToNormalizedRadius(distance: Double, maxRange: Double): Float {
    if (distance <= 0) return 0f
    if (distance >= maxRange) return 1f
    return (ln(distance + 1) / ln(maxRange + 1)).toFloat().coerceIn(0f, 1f)
}
