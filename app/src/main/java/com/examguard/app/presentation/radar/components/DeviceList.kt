package com.examguard.app.presentation.radar.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.examguard.app.domain.model.DetectedDevice
import com.examguard.app.domain.model.ProximityZone
import com.examguard.app.presentation.theme.NeonAmber
import com.examguard.app.presentation.theme.NeonGreen
import com.examguard.app.presentation.theme.NeonRed
import com.examguard.app.presentation.theme.RadarCard
import com.examguard.app.presentation.theme.TextPrimary
import com.examguard.app.presentation.theme.TextSecondary
import java.util.Locale

@Composable
fun DeviceList(
    devices: List<DetectedDevice>,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 4.dp)
    ) {
        if (devices.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text("No devices detected", color = TextSecondary, fontSize = 13.sp)
                }
            }
        }
        items(devices, key = { it.address }) { device -> DeviceRow(device) }
    }
}

@Composable
private fun DeviceRow(device: DetectedDevice) {
    val zoneColor = when (device.zone) {
        ProximityZone.CRITICAL, ProximityZone.CLOSE -> NeonRed
        ProximityZone.MEDIUM -> NeonAmber
        ProximityZone.FAR -> NeonGreen
        ProximityZone.OUT_OF_RANGE -> TextSecondary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(RadarCard)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.width(4.dp).height(38.dp)
                .clip(RoundedCornerShape(2.dp)).background(zoneColor)
        )
        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = device.displayName,
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Text(text = device.address, color = TextSecondary, fontSize = 11.sp, maxLines = 1)
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = String.format(Locale.US, "%.1f m", device.distance),
                color = zoneColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Text(text = "${device.rawRssi} dBm", color = TextSecondary, fontSize = 11.sp)
        }
    }
}
