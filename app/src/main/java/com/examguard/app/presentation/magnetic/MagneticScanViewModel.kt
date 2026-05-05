package com.examguard.app.presentation.magnetic

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.examguard.app.audio.AudioFeedbackEngine
import com.examguard.app.domain.model.ProximityZone
import com.examguard.app.sensors.MagneticAnomalyDetector
import com.examguard.app.sensors.MagneticState
import com.examguard.app.sensors.MagneticZone
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MagneticScanViewModel @Inject constructor(
    private val detector: MagneticAnomalyDetector,
    private val audioEngine: AudioFeedbackEngine
) : ViewModel() {

    private val _samples = MutableStateFlow<List<Float>>(emptyList())
    val samples: StateFlow<List<Float>> = _samples.asStateFlow()

    private val _audioEnabled = MutableStateFlow(true)
    val audioEnabled: StateFlow<Boolean> = _audioEnabled.asStateFlow()

    val state: StateFlow<MagneticState> = detector.state

    private var sampleJob: Job? = null

    init {
        // Mirror the detector's output to the audio engine so the user gets
        // the same beep cadence pattern they're used to from the BLE scanner.
        detector.state.onEach { s ->
            if (s.isScanning && _audioEnabled.value) {
                audioEngine.updateZone(toProximityZone(s.zone))
            } else {
                audioEngine.stop()
            }
        }.launchIn(viewModelScope)
    }

    fun isAvailable(): Boolean = detector.isAvailable()

    fun startScan() {
        if (!detector.isAvailable()) return
        detector.start()

        // Sampling job for the waveform UI — collects the live magnitude
        // every 40 ms (~25 Hz, plenty for a smooth-looking line).
        sampleJob?.cancel()
        sampleJob = viewModelScope.launch {
            val buffer = ArrayDeque<Float>()
            while (true) {
                val mag = detector.state.value.currentMagnitude.toFloat()
                if (mag > 0f) {
                    if (buffer.size >= MAX_SAMPLES) buffer.removeFirst()
                    buffer.addLast(mag)
                    _samples.value = buffer.toList()
                }
                delay(40)
            }
        }
    }

    fun stopScan() {
        detector.stop()
        sampleJob?.cancel()
        sampleJob = null
        audioEngine.stop()
    }

    fun calibrate() {
        if (!detector.state.value.isScanning) detector.start()
        detector.startCalibration()
    }

    fun setSensitivity(s: Float) {
        detector.sensitivity = s.coerceIn(0f, 1f)
    }

    fun toggleAudio() {
        val v = !_audioEnabled.value
        _audioEnabled.value = v
        audioEngine.setEnabled(v)
        if (!v) audioEngine.stop()
    }

    /**
     * Map MagneticZone → ProximityZone so the existing AudioFeedbackEngine
     * can be reused without changes (DRY).
     */
    private fun toProximityZone(z: MagneticZone): ProximityZone = when (z) {
        MagneticZone.CLEAR      -> ProximityZone.OUT_OF_RANGE
        MagneticZone.SUSPICIOUS -> ProximityZone.FAR
        MagneticZone.DETECTED   -> ProximityZone.MEDIUM
        MagneticZone.STRONG     -> ProximityZone.CRITICAL
    }

    override fun onCleared() {
        stopScan()
        super.onCleared()
    }

    companion object {
        private const val MAX_SAMPLES = 80
    }
}
