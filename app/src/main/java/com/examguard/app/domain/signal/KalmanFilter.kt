package com.examguard.app.domain.signal

/**
 * 1-Dimensional Kalman Filter optimized for BLE RSSI smoothing.
 *
 * State model: x_k = x_{k-1} + w_k (random-walk)
 * Measurement model: z_k = x_k + v_k
 *
 * Q (process noise): how much we expect RSSI to drift. Small ≈ 0.008.
 * R (measurement noise): how much we distrust each sample. BLE ≈ 2-4.
 */
class KalmanFilter(
    private val processNoise: Double = 0.008,
    private val measurementNoise: Double = 2.5,
    initialEstimate: Double = -70.0,
    initialErrorCovariance: Double = 1.0
) {
    private var estimate: Double = initialEstimate
    private var errorCovariance: Double = initialErrorCovariance
    private var initialized: Boolean = false

    fun filter(measurement: Double): Double {
        if (!initialized) {
            estimate = measurement
            initialized = true
            return estimate
        }
        val predictedEstimate = estimate
        val predictedErrorCovariance = errorCovariance + processNoise

        val kalmanGain = predictedErrorCovariance / (predictedErrorCovariance + measurementNoise)
        estimate = predictedEstimate + kalmanGain * (measurement - predictedEstimate)
        errorCovariance = (1.0 - kalmanGain) * predictedErrorCovariance
        return estimate
    }

    fun reset() {
        initialized = false
        errorCovariance = 1.0
    }

    fun currentEstimate(): Double = estimate
}
