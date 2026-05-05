package com.examguard.app.presentation.magnetic.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.examguard.app.presentation.theme.NeonAmber
import com.examguard.app.presentation.theme.NeonGreen
import com.examguard.app.presentation.theme.NeonRed
import com.examguard.app.presentation.theme.RadarCard
import com.examguard.app.presentation.theme.TextPrimary
import com.examguard.app.presentation.theme.TextSecondary

/**
 * Linear vertical bar meter for the magnetic scanner.
 *
 * Visually distinct from the radar's circular speedometer:
 *   - Vertical orientation (like a thermometer or audio VU-meter)
 *   - Segmented LED-style fill that grows from bottom to top
 *   - Color zones are stacked: green at bottom, amber middle, red top
 *   - Side scale shows "0", "Low", "Mid", "High", "MAX"
 *   - A peak indicator that briefly stays at the highest recent value
 */
@Composable
fun LinearBarMeter(
    score: Float,                  // 0..1
    label: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val animated = remember { Animatable(0f) }
    LaunchedEffect(score) {
        animated.animateTo(
            targetValue = score,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
        )
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // ---- Side scale labels ----
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.End
        ) {
            ScaleLabel("MAX", NeonRed)
            ScaleLabel("HIGH", NeonRed.copy(alpha = 0.7f))
            ScaleLabel("MID", NeonAmber)
            ScaleLabel("LOW", NeonGreen.copy(alpha = 0.8f))
            ScaleLabel("0", TextSecondary)
        }

        // ---- Bar canvas ----
        Box(
            modifier = Modifier
                .width(72.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0F1626))
                .padding(6.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val segmentCount = 24
                val gap = 3f
                val segmentH = (h - gap * (segmentCount - 1)) / segmentCount

                // Number of "lit" segments (rounded UP so even tiny signals show 1)
                val activeCount = (animated.value * segmentCount).toInt().let {
                    if (animated.value > 0f && it == 0) 1 else it
                }

                for (i in 0 until segmentCount) {
                    // Index 0 = top of bar, segmentCount-1 = bottom
                    val fromBottom = segmentCount - 1 - i
                    val frac = fromBottom / (segmentCount - 1).toFloat()

                    val color = when {
                        frac >= 0.75f -> NeonRed
                        frac >= 0.45f -> NeonAmber
                        else          -> NeonGreen
                    }

                    val isActive = fromBottom < activeCount
                    val segColor = if (isActive) color
                                   else color.copy(alpha = 0.10f)

                    val top = i * (segmentH + gap)

                    // Glow for active segments
                    if (isActive) {
                        drawRoundRect(
                            brush = Brush.radialGradient(
                                colors = listOf(color.copy(alpha = 0.4f), Color.Transparent),
                                center = Offset(w / 2f, top + segmentH / 2f),
                                radius = w
                            ),
                            topLeft = Offset(0f, top - 2f),
                            size = androidx.compose.ui.geometry.Size(w, segmentH + 4f),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f)
                        )
                    }

                    drawRoundRect(
                        color = segColor,
                        topLeft = Offset(0f, top),
                        size = androidx.compose.ui.geometry.Size(w, segmentH),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f)
                    )
                }
            }
        }

        Spacer(Modifier.width(16.dp))

        // ---- Right side: numerical + label ----
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.5.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${(score * 100).toInt()}%",
                color = when {
                    score >= 0.75f -> NeonRed
                    score >= 0.45f -> NeonAmber
                    else           -> NeonGreen
                },
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold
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

@Composable
private fun ScaleLabel(text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text,
            color = color,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
        Spacer(Modifier.width(4.dp))
        Box(
            Modifier
                .width(8.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(color)
        )
    }
}
