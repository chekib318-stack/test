package com.examguard.app.presentation.radar

import android.Manifest
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.examguard.app.domain.model.ProximityZone
import com.examguard.app.presentation.radar.components.DeviceList
import com.examguard.app.presentation.radar.components.RadarCanvas
import com.examguard.app.presentation.radar.components.SpeedometerGauge
import com.examguard.app.presentation.theme.NeonAmber
import com.examguard.app.presentation.theme.NeonGreen
import com.examguard.app.presentation.theme.NeonRed
import com.examguard.app.presentation.theme.RadarBg
import com.examguard.app.presentation.theme.RadarCard
import com.examguard.app.presentation.theme.RadarSurface
import com.examguard.app.presentation.theme.TextPrimary
import com.examguard.app.presentation.theme.TextSecondary
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun RadarScreen(
    onBack: () -> Unit = {},
    viewModel: RadarViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    val permissions = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(Manifest.permission.BLUETOOTH_SCAN)
            add(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val permState = rememberMultiplePermissionsState(permissions)

    LaunchedEffect(permState.allPermissionsGranted) {
        if (permState.allPermissionsGranted) viewModel.onPermissionsGranted()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("ExamGuard Radar", fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            androidx.compose.material.icons.Icons.Default.ArrowBack,
                            "Back",
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::toggleAudio) {
                        Icon(
                            if (state.audioEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                            contentDescription = "Toggle audio",
                            tint = if (state.audioEnabled) NeonGreen else TextSecondary
                        )
                    }
                    IconButton(onClick = viewModel::clearDevices) {
                        Icon(Icons.Default.Refresh, "Clear", tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = RadarBg)
            )
        },
        containerColor = RadarBg
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)
        ) {
            StatusBanner(
                isScanning = state.isScanning,
                bluetoothOn = state.bluetoothEnabled,
                zone = state.currentZone,
                deviceCount = state.devices.size
            )

            Spacer(Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(RadarSurface)
                    .padding(12.dp)
            ) {
                RadarCanvas(devices = state.devices)
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(RadarSurface)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SpeedometerGauge(
                    dangerLevel = state.dangerLevel,
                    subtitle = state.nearestDevice?.displayName ?: "No target",
                    modifier = Modifier.weight(1f).heightIn(max = 220.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricTile("NEAREST", state.nearestDevice?.let { "%.2f m".format(it.distance) } ?: "—")
                    MetricTile("RSSI", state.nearestDevice?.let { "${it.rawRssi} dBm" } ?: "—")
                    MetricTile("ZONE", state.currentZone.name)
                    MetricTile("DEVICES", "${state.devices.size}")
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                "Tracked devices",
                color = TextSecondary,
                fontSize = 11.sp,
                letterSpacing = 1.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )
            DeviceList(
                devices = state.devices,
                modifier = Modifier.weight(1f).fillMaxWidth()
            )

            ControlButton(
                isScanning = state.isScanning,
                permissionsGranted = permState.allPermissionsGranted,
                onRequestPermissions = { permState.launchMultiplePermissionRequest() },
                onStart = viewModel::startScan,
                onStop = viewModel::stopScan
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun StatusBanner(
    isScanning: Boolean,
    bluetoothOn: Boolean,
    zone: ProximityZone,
    deviceCount: Int
) {
    val color = when {
        !bluetoothOn -> NeonRed
        !isScanning -> TextSecondary
        zone == ProximityZone.CRITICAL || zone == ProximityZone.CLOSE -> NeonRed
        zone == ProximityZone.MEDIUM -> NeonAmber
        else -> NeonGreen
    }
    val label = when {
        !bluetoothOn -> "Bluetooth is OFF"
        !isScanning -> "Idle — tap START"
        zone == ProximityZone.CRITICAL -> "⚠  DEVICE VERY CLOSE"
        zone == ProximityZone.CLOSE -> "Device nearby"
        zone == ProximityZone.MEDIUM -> "Scanning — device in range"
        zone == ProximityZone.FAR -> "Scanning — weak signal"
        else -> "Scanning…"
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(color)
        )
        Spacer(Modifier.width(10.dp))
        Text(label, color = color, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        Spacer(Modifier.weight(1f))
        Text("$deviceCount devices", color = TextSecondary, fontSize = 12.sp)
    }
}

@Composable
private fun MetricTile(label: String, value: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(RadarCard)
            .padding(10.dp)
    ) {
        Text(label, color = TextSecondary, fontSize = 10.sp, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(2.dp))
        Text(value, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ControlButton(
    isScanning: Boolean,
    permissionsGranted: Boolean,
    onRequestPermissions: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit
) {
    val label = when {
        !permissionsGranted -> "GRANT PERMISSIONS"
        isScanning -> "STOP SCANNING"
        else -> "START SCANNING"
    }
    val color = when {
        !permissionsGranted -> NeonAmber
        isScanning -> NeonRed
        else -> NeonGreen
    }
    Button(
        onClick = {
            when {
                !permissionsGranted -> onRequestPermissions()
                isScanning -> onStop()
                else -> onStart()
            }
        },
        modifier = Modifier.fillMaxWidth().height(56.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = RadarBg),
        shape = RoundedCornerShape(14.dp)
    ) {
        Text(label, fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
    }
}
