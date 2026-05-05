package com.examguard.app.presentation.radar.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.examguard.app.presentation.theme.NeonAmber
import com.examguard.app.presentation.theme.NeonGreen
import com.examguard.app.presentation.theme.NeonRed
import com.examguard.app.presentation.theme.TextPrimary
import com.examguard.app.presentation.theme.TextSecondary
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SpeedometerGauge(
    dangerLevel: Int,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val animatedLevel = remember { Animatable(0f) }
    LaunchedEffect(dangerLevel) {
        animatedLevel.animateTo(
            targetValue = dangerLevel.toFloat(),
            animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing)
        )
    }

    val arcStart = 150f
    val arcSweep = 240f

    Box(modifier = modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {

        Canvas(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
            val stroke = size.minDimension * 0.09f
            val inset = stroke / 2f + size.minDimension * 0.06f
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = Color(0xFF1F2B44),
                startAngle = arcStart,
                sweepAngle = arcSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )

            val activeSweep = arcSweep * (animatedLevel.value / 100f)
            val brush = Brush.sweepGradient(
                colors = listOf(NeonGreen, NeonGreen, NeonAmber, NeonRed, NeonRed),
                center = Offset(size.width / 2f, size.height / 2f)
            )
            drawArc(
                brush = brush,
                startAngle = arcStart,
                sweepAngle = activeSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )

            val cx = size.width / 2f
            val cy = size.height / 2f
            val outerR = (size.minDimension / 2f) - inset + stroke / 2f
            val innerR = outerR - stroke * 1.4f
            val innerRShort = outerR - stroke * 0.7f
            for (i in 0..10) {
                val frac = i / 10f
                val angleDeg = arcStart + arcSweep * frac
                val rad = Math.toRadians(angleDeg.toDouble())
                val isMajor = (i % 5 == 0)
                val ir = if (isMajor) innerR else innerRShort
                val x1 = cx + cos(rad).toFloat() * ir
                val y1 = cy + sin(rad).toFloat() * ir
                val x2 = cx + cos(rad).toFloat() * outerR
                val y2 = cy + sin(rad).toFloat() * outerR
                drawLine(
                    color = if (isMajor) TextPrimary else TextSecondary,
                    start = Offset(x1, y1),
                    end = Offset(x2, y2),
                    strokeWidth = if (isMajor) 3f else 1.5f
                )
            }

            val needleAngle = arcStart + arcSweep * (animatedLevel.value / 100f)
            rotate(degrees = needleAngle - 90f, pivot = Offset(cx, cy)) {
                val needleLen = outerR * 0.92f
                val needleColor = when {
                    animatedLevel.value >= 75f -> NeonRed
                    animatedLevel.value >= 45f -> NeonAmber
                    else -> NeonGreen
                }
                val path = Path().apply {
                    moveTo(cx - 6f, cy)
                    lineTo(cx + 6f, cy)
                    lineTo(cx + 2f, cy - needleLen)
                    lineTo(cx - 2f, cy - needleLen)
                    close()
                }
                drawPath(path, color = needleColor)
            }

            drawCircle(color = Color(0xFF1A2236), radius = stroke * 0.7f, center = Offset(cx, cy))
            drawCircle(color = TextPrimary, radius = stroke * 0.25f, center = Offset(cx, cy))
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(20.dp))
            Text(
                text = "${dangerLevel}%",
                color = when {
                    dangerLevel >= 75 -> NeonRed
                    dangerLevel >= 45 -> NeonAmber
                    else -> NeonGreen
                },
                fontSize = 54.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "DANGER LEVEL",
                color = TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 2.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = subtitle,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
