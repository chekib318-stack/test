package com.examguard.app.domain.repository

import com.examguard.app.domain.model.DetectedDevice
import kotlinx.coroutines.flow.StateFlow

interface DeviceRepository {
    val devices: StateFlow<List<DetectedDevice>>
    val isScanning: StateFlow<Boolean>
    fun startTracking()
    fun stopTracking()
    fun clearDevices()
    fun setEnvironmentalFactor(n: Double)
}
