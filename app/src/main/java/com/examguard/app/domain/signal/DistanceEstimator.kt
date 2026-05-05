package com.examguard.app.domain.signal

import kotlin.math.pow

/**
 * Hybrid BLE distance estimator.
 *
 * Pipeline: Raw RSSI → OutlierRemoval → Kalman → MovingAvg → Log-distance path-loss → distance
 *
 * d = 10 ^ ((TxPower - RSSI) / (10 * n))
 *   TxPower : RSSI at 1m (advertised or default -59 dBm)
 *   n       : path-loss exponent (2.0 free space, 3.0 classroom default)
 */
class DistanceEstimator(
    private val txPower: Int = DEFAULT_TX_POWER,
    var environmentalFactor: Double = DEFAULT_PATH_LOSS_EXPONENT
) {
    private val outlierFilter = OutlierRemoval()
    private val kalmanFilter = KalmanFilter()
    private val movingAverage = MovingAverage(windowSize = 4)

    var smoothedRssi: Double = -70.0
        private set

    fun update(rawRssi: Int): Double? {
        val accepted = outlierFilter.accept(rawRssi.toDouble()) ?: return null
        val kalmanOutput = kalmanFilter.filter(accepted)
        val finalRssi = movingAverage.add(kalmanOutput)
        smoothedRssi = finalRssi
        return rssiToDistance(finalRssi)
    }

    private fun rssiToDistance(rssi: Double): Double {
        if (rssi >= 0) return 0.1
        val exponent = (txPower - rssi) / (10.0 * environmentalFactor)
        return 10.0.pow(exponent).coerceIn(0.1, 50.0)
    }

    fun reset() {
        outlierFilter.reset(); kalmanFilter.reset(); movingAverage.reset()
    }

    companion object {
        const val DEFAULT_TX_POWER = -59
        const val DEFAULT_PATH_LOSS_EXPONENT = 3.0
    }
}
