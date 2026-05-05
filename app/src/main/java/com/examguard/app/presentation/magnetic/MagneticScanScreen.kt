package com.examguard.app.presentation.magnetic

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.examguard.app.presentation.magnetic.components.LinearBarMeter
import com.examguard.app.presentation.magnetic.components.MagneticWaveform
import com.examguard.app.presentation.theme.NeonAmber
import com.examguard.app.presentation.theme.NeonGreen
import com.examguard.app.presentation.theme.NeonRed
import com.examguard.app.presentation.theme.RadarBg
import com.examguard.app.presentation.theme.RadarCard
import com.examguard.app.presentation.theme.RadarSurface
import com.examguard.app.presentation.theme.TextPrimary
import com.examguard.app.presentation.theme.TextSecondary
import com.examguard.app.sensors.MagneticZone
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MagneticScanScreen(
    onBack: () -> Unit,
    viewModel: MagneticScanViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val samples by viewModel.samples.collectAsStateWithLifecycle()
    val audioOn by viewModel.audioEnabled.collectAsStateWithLifecycle()

    var sensitivity by remember { mutableFloatStateOf(0.5f) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Magnetic Scanner",
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Back", tint = TextPrimary)
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::toggleAudio) {
                        Icon(
                            if (audioOn) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                            contentDescription = "Toggle audio",
                            tint = if (audioOn) NeonGreen else TextSecondary
                        )
                    }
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
                .padding(horizontal = 16.dp)
        ) {

            // ==== Range warning banner ====
            RangeWarningBanner()

            Spacer(Modifier.height(12.dp))

            if (!viewModel.isAvailable()) {
                UnavailableMessage()
                return@Scaffold
            }

            // ==== Bar meter card ====
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(RadarSurface)
                    .padding(16.dp)
            ) {
                LinearBarMeter(
                    score = state.anomalyScore,
                    label = "ANOMALY LEVEL",
                    subtitle = zoneLabel(state.zone),
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(Modifier.height(12.dp))

            // ==== Waveform card ====
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(RadarSurface)
                    .padding(12.dp)
            ) {
                Text(
                    "Magnetic field magnitude (µT)",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.5.sp
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(RadarBg)
                ) {
                    MagneticWaveform(
                        samples = samples,
                        baseline = state.baselineMagnitude.toFloat(),
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // ==== Metrics row ====
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricChip("|B|", "%.1f µT".format(Locale.US, state.currentMagnitude), Modifier.weight(1f))
                MetricChip("Δ", "%.1f µT".format(Locale.US, state.staticDeviation), Modifier.weight(1f))
                MetricChip("AC", "%.2f µT".format(Locale.US, state.acEnergy), Modifier.weight(1f))
            }

            Spacer(Modifier.height(12.dp))

            // ==== Sensitivity slider ====
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(RadarCard)
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Tune, null, tint = TextSecondary,
                        modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "SENSITIVITY",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        "${(sensitivity * 100).toInt()}%",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = sensitivity,
                    onValueChange = {
                        sensitivity = it
                        viewModel.setSensitivity(it)
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = NeonGreen,
                        activeTrackColor = NeonGreen,
                        inactiveTrackColor = NeonGreen.copy(alpha = 0.2f)
                    )
                )
            }

            Spacer(Modifier.height(12.dp))

            // ==== Calibration row ====
            if (state.isCalibrating) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(NeonAmber.copy(alpha = 0.12f))
                        .padding(12.dp)
                ) {
                    Text(
                        "Calibrating — keep phone away from suspected devices",
                        color = NeonAmber,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { state.calibrationProgress },
                        color = NeonAmber,
                        trackColor = NeonAmber.copy(alpha = 0.2f),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(12.dp))
            }

            Spacer(Modifier.weight(1f))

            // ==== Buttons ====
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = viewModel::calibrate,
                    enabled = !state.isCalibrating,
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("CALIBRATE", fontWeight = FontWeight.Bold,
                        fontSize = 13.sp, letterSpacing = 1.sp)
                }

                Button(
                    onClick = {
                        if (state.isScanning) viewModel.stopScan()
                        else viewModel.startScan()
                    },
                    modifier = Modifier.weight(1.5f).height(52.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.isScanning) NeonRed else NeonGreen,
                        contentColor = RadarBg
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        if (state.isScanning) "STOP" else "START SCANNING",
                        fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun RangeWarningBanner() {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(NeonAmber.copy(alpha = 0.10f))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Default.Warning,
            null,
            tint = NeonAmber,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                "VERY-SHORT-RANGE MODE (< 20 cm)",
                color = NeonAmber,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "Designed for inductive earpieces & magnetic loops. Hold the phone close to the suspected zone (collar, pocket, ear).",
                color = TextPrimary,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun MetricChip(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(RadarCard)
            .padding(10.dp)
    ) {
        Text(label, color = TextSecondary, fontSize = 10.sp, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(2.dp))
        Text(value, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun UnavailableMessage() {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(NeonRed.copy(alpha = 0.12f))
            .padding(20.dp)
    ) {
        Text(
            "This device has no magnetometer sensor. The magnetic scanner is unavailable.",
            color = NeonRed,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private fun zoneLabel(z: MagneticZone): String = when (z) {
    MagneticZone.CLEAR      -> "Clear — no anomaly"
    MagneticZone.SUSPICIOUS -> "Slight anomaly — keep moving"
    MagneticZone.DETECTED   -> "ANOMALY DETECTED"
    MagneticZone.STRONG     -> "⚠  STRONG MAGNETIC SOURCE"
}
