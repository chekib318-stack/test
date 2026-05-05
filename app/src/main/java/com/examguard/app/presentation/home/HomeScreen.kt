package com.examguard.app.presentation.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.examguard.app.presentation.theme.NeonBlue
import com.examguard.app.presentation.theme.NeonGreen
import com.examguard.app.presentation.theme.RadarBg
import com.examguard.app.presentation.theme.RadarCard
import com.examguard.app.presentation.theme.RadarSurface
import com.examguard.app.presentation.theme.TextPrimary
import com.examguard.app.presentation.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenRadar: () -> Unit,
    onOpenMagnetic: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("ExamGuard", fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = RadarBg)
            )
        },
        containerColor = RadarBg
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(8.dp))

            Text(
                "DETECTION MODE",
                color = TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.sp
            )

            // ===== Bluetooth Radar Card =====
            ModeCard(
                title = "BLUETOOTH RADAR",
                subtitle = "Long range — up to 10 m",
                description = "Detects phones, smart watches, BLE earbuds, hidden cameras and any device broadcasting on Bluetooth Low Energy.",
                icon = Icons.Default.Bluetooth,
                accent = NeonGreen,
                onClick = onOpenRadar
            )

            // ===== Magnetic Scanner Card =====
            ModeCard(
                title = "MAGNETIC SCANNER",
                subtitle = "Very short range — < 20 cm",
                description = "For inductive earpieces (\"VIP / Pro / Spy\") and concealed magnetic loops. Pass the phone close to the suspected zone.",
                icon = Icons.Default.Sensors,
                accent = NeonBlue,
                onClick = onOpenMagnetic
            )

            Spacer(Modifier.weight(1f))

            // ===== Footer guidance =====
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(RadarCard)
                    .padding(14.dp)
            ) {
                Column {
                    Text(
                        "ℹ  RECOMMENDED PROTOCOL",
                        color = TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "1. Open Bluetooth Radar at exam start — leave it running on the desk to monitor the whole room.\n\n" +
                        "2. If a student is suspected, switch to Magnetic Scanner and pass the phone close (< 20 cm) to their collar, ear and pockets.\n\n" +
                        "3. Always combine with visual inspection.",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ModeCard(
    title: String,
    subtitle: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        RadarSurface,
                        RadarSurface.copy(alpha = 0.8f)
                    )
                )
            )
            .clickable(onClick = onClick)
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Icon disc with glow
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.25f), Color.Transparent)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = accent, modifier = Modifier.size(24.dp))
                }
            }

            Spacer(Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    subtitle,
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    description,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }

            Icon(
                Icons.Default.ChevronRight,
                null,
                tint = accent,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}
