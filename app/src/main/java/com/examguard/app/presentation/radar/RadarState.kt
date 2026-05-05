package com.examguard.app.presentation.radar

import com.examguard.app.domain.model.DetectedDevice
import com.examguard.app.domain.model.ProximityZone

data class RadarState(
    val isScanning: Boolean = false,
    val devices: List<DetectedDevice> = emptyList(),
    val nearestDevice: DetectedDevice? = null,
    val dangerLevel: Int = 0,
    val currentZone: ProximityZone = ProximityZone.OUT_OF_RANGE,
    val audioEnabled: Boolean = true,
    val environmentalFactor: Double = 3.0,
    val permissionsGranted: Boolean = false,
    val bluetoothEnabled: Boolean = true
)
