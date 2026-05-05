package com.examguard.app.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.ArrayDeque
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Magnetic anomaly detector for short-range (< 20 cm) inductive earpiece detection.
 *
 * --- HOW IT WORKS ---
 *
 * Inductive earpieces require a conductive loop (worn around the neck or shoulders)
 * that generates an oscillating magnetic field at speech frequencies. This field
 * perturbs the phone's built-in 3-axis magnetometer.
 *
 * Detection strategy: a hybrid score that combines two signals.
 *
 *   1) STATIC DEVIATION
 *      Compute |B| = sqrt(x²+y²+z²) and compare against the calibrated baseline
 *      (Earth's field ≈ 25-65 µT). A nearby ferromagnetic mass or a steady bias
 *      from a powered loop shows up here.
 *
 *   2) AC VARIANCE (the actually useful signal)
 *      An active inductive loop modulates |B| with the speech envelope. We compute
 *      the rolling variance (≈ AC power) of |B| and flag anything well above the
 *      baseline noise floor measured during calibration.
 *
 * The final anomaly score in [0..1] is a weighted blend of the two, leaning
 * heavily on AC variance because the static reading drifts a lot just from
 * rotating the phone.
 *
 * --- LIMITATIONS (be honest with the user) ---
 *
 * - Range: 5–20 cm. Magnetic near-fields fall off as 1/r³.
 * - Sample rate: Android caps the magnetometer at ~50–200 Hz depending on hardware,
 *   so we can detect the speech ENVELOPE but not reconstruct audio.
 * - False positives: phone screens, chargers, fans, fluorescent lights, metal
 *   pencil cases all create local magnetic noise.
 * - Modern earpieces using high-frequency carriers (50+ kHz) are invisible to
 *   the phone's magnetometer because of internal anti-aliasing filters.
 *
 * Always combine this with visual inspection and a hand-held metal detector.
 */
@Singleton
class MagneticAnomalyDetector @Inject constructor(
    @ApplicationContext context: Context
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val magnetometer: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    // ----- Public state exposed to the UI -----

    private val _state = MutableStateFlow(MagneticState())
    val state: StateFlow<MagneticState> = _state.asStateFlow()

    // ----- Internal state -----

    /** Raw magnitude samples, sliding window. */
    private val window = ArrayDeque<Double>(WINDOW_SIZE)

    /** Baseline (Earth field magnitude) captured during calibration. */
    private var baselineMagnitude: Double = 50.0

    /** Baseline AC noise (std-dev during calibration). */
    private var baselineNoise: Double = 1.0

    /** Calibration in-progress samples. */
    private var calibrationSamples: MutableList<Double>? = null

    /** Sensitivity in [0..1]; higher = more aggressive (more false positives). */
    @Volatile var sensitivity: Float = 0.5f

    fun isAvailable(): Boolean = magnetometer != null

    fun start() {
        val sensor = magnetometer ?: return
        sensorManager.registerListener(
            this,
            sensor,
            SensorManager.SENSOR_DELAY_FASTEST
        )
        _state.value = _state.value.copy(isScanning = true, available = true)
    }

    fun stop() {
        sensorManager.unregisterListener(this)
        _state.value = _state.value.copy(isScanning = false)
    }

    /**
     * Run a 4-second baseline calibration. The user is supposed to hold the phone
     * still in a "neutral" location (away from any suspected device) during this.
     */
    fun startCalibration() {
        calibrationSamples = mutableListOf()
        _state.value = _state.value.copy(isCalibrating = true, calibrationProgress = 0f)
    }

    private fun finishCalibration() {
        val samples = calibrationSamples ?: return
        if (samples.size >= 20) {
            baselineMagnitude = samples.average()
            val variance = samples.map { (it - baselineMagnitude).pow(2) }.average()
            baselineNoise = max(sqrt(variance), 0.5)
        }
        calibrationSamples = null
        _state.value = _state.value.copy(
            isCalibrating = false,
            calibrationProgress = 1f,
            baselineMagnitude = baselineMagnitude,
            baselineNoise = baselineNoise
        )
    }

    // ----- SensorEventListener -----

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_MAGNETIC_FIELD) return

        val x = event.values[0].toDouble()
        val y = event.values[1].toDouble()
        val z = event.values[2].toDouble()
        val magnitude = sqrt(x * x + y * y + z * z)

        // ---- Calibration mode: just collect samples ----
        calibrationSamples?.let { samples ->
            samples.add(magnitude)
            val progress = (samples.size.toFloat() / CALIBRATION_TARGET_SAMPLES).coerceAtMost(1f)
            _state.value = _state.value.copy(calibrationProgress = progress)
            if (samples.size >= CALIBRATION_TARGET_SAMPLES) finishCalibration()
            return
        }

        // ---- Normal scanning ----
        if (window.size == WINDOW_SIZE) window.removeFirst()
        window.addLast(magnitude)
        if (window.size < MIN_SAMPLES_FOR_DETECTION) return

        // 1) Static deviation
        val staticDeviation = abs(magnitude - baselineMagnitude)
        val staticZScore = staticDeviation / baselineNoise

        // 2) AC variance over the last AC_WINDOW samples
        val recent = ArrayList<Double>(AC_WINDOW)
        val it = window.descendingIterator()
        var i = 0
        while (it.hasNext() && i < AC_WINDOW) { recent.add(it.next()); i++ }
        val recentMean = recent.average()
        val recentVar = recent.map { (it - recentMean).pow(2) }.average()
        val acEnergy = sqrt(recentVar)
        val acZScore = acEnergy / baselineNoise

        // 3) Hybrid score with sensitivity
        val sensitivityMultiplier = 0.5f + sensitivity * 1.5f  // 0.5x..2.0x
        val rawScore = (
            STATIC_WEIGHT  * (staticZScore / STATIC_NORMALIZER) +
            AC_WEIGHT      * (acZScore     / AC_NORMALIZER)
        ) * sensitivityMultiplier

        val anomaly = rawScore.coerceIn(0.0, 1.0).toFloat()

        _state.value = _state.value.copy(
            currentMagnitude = magnitude,
            staticDeviation = staticDeviation,
            acEnergy = acEnergy,
            anomalyScore = anomaly,
            zone = MagneticZone.fromScore(anomaly)
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    companion object {
        // ~2 seconds of samples at 50 Hz
        private const val WINDOW_SIZE = 100
        private const val AC_WINDOW = 25
        private const val MIN_SAMPLES_FOR_DETECTION = 30

        // ~4 seconds at 50 Hz
        private const val CALIBRATION_TARGET_SAMPLES = 200

        // Score normalization — chosen empirically to map typical "alarm-level"
        // signals to anomaly score ≈ 0.7-1.0.
        private const val STATIC_NORMALIZER = 6.0     // z-score that should map to 1.0
        private const val AC_NORMALIZER = 4.0
        private const val STATIC_WEIGHT = 0.30
        private const val AC_WEIGHT = 0.70
    }
}
