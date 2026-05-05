package com.examguard.app.presentation.radar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.examguard.app.audio.AudioFeedbackEngine
import com.examguard.app.data.ble.BleScanner
import com.examguard.app.domain.model.ProximityZone
import com.examguard.app.domain.repository.DeviceRepository
import com.examguard.app.service.ScanForegroundService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

@HiltViewModel
class RadarViewModel @Inject constructor(
    application: Application,
    private val deviceRepository: DeviceRepository,
    private val bleScanner: BleScanner,
    private val audioEngine: AudioFeedbackEngine
) : AndroidViewModel(application) {

    private val _audioEnabled = MutableStateFlow(true)
    private val _envFactor = MutableStateFlow(3.0)
    private val _permissionsGranted = MutableStateFlow(false)

    private val _state = MutableStateFlow(RadarState())
    val state: StateFlow<RadarState> = _state.asStateFlow()

    init {
        combine(
            deviceRepository.devices,
            deviceRepository.isScanning,
            _audioEnabled,
            _envFactor,
            _permissionsGranted
        ) { values ->
            @Suppress("UNCHECKED_CAST")
            val devices = values[0] as List<com.examguard.app.domain.model.DetectedDevice>
            val scanning = values[1] as Boolean
            val audioOn = values[2] as Boolean
            val env = values[3] as Double
            val perms = values[4] as Boolean

            val nearest = devices.firstOrNull()
            val zone = nearest?.zone ?: ProximityZone.OUT_OF_RANGE
            val danger = computeDanger(nearest?.distance)

            RadarState(
                isScanning = scanning,
                devices = devices,
                nearestDevice = nearest,
                dangerLevel = danger,
                currentZone = zone,
                audioEnabled = audioOn,
                environmentalFactor = env,
                permissionsGranted = perms,
                bluetoothEnabled = bleScanner.isBluetoothReady()
            )
        }.onEach { newState ->
            _state.value = newState
            if (newState.audioEnabled && newState.isScanning) {
                audioEngine.updateZone(newState.currentZone)
            } else {
                audioEngine.stop()
            }
        }.launchIn(viewModelScope)
    }

    fun onPermissionsGranted() { _permissionsGranted.value = true }

    fun startScan() {
        if (!_permissionsGranted.value) return
        ScanForegroundService.start(getApplication())
    }

    fun stopScan() {
        ScanForegroundService.stop(getApplication())
        audioEngine.stop()
    }

    fun toggleAudio() {
        val newVal = !_audioEnabled.value
        _audioEnabled.value = newVal
        audioEngine.setEnabled(newVal)
        if (!newVal) audioEngine.stop()
    }

    fun setEnvironmentalFactor(n: Double) {
        _envFactor.value = n
        deviceRepository.setEnvironmentalFactor(n)
    }

    fun clearDevices() { deviceRepository.clearDevices() }

    override fun onCleared() {
        audioEngine.release()
        super.onCleared()
    }

    private fun computeDanger(distance: Double?): Int {
        if (distance == null) return 0
        return when {
            distance < 1.0  -> 100
            distance < 2.5  -> (100 - ((distance - 1.0) / 1.5) * 25).toInt()
            distance < 5.0  -> (75  - ((distance - 2.5) / 2.5) * 30).toInt()
            distance < 10.0 -> (45  - ((distance - 5.0) / 5.0) * 25).toInt()
            else            -> (20  - ((distance - 10.0) / 10.0) * 15).toInt().coerceAtLeast(5)
        }.coerceIn(0, 100)
    }
}
