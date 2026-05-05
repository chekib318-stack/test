package com.examguard.app.sensors

/**
 * Magnetic threat zones based on anomaly score.
 * Tuned so that "ambient noise" stays in CLEAR while a held cell phone or active
 * inductive loop within ~15 cm reaches DETECTED or higher.
 */
enum class MagneticZone(val maxScore: Float) {
    CLEAR(0.25f),
    SUSPICIOUS(0.50f),
    DETECTED(0.75f),
    STRONG(1.0f);

    companion object {
        fun fromScore(score: Float): MagneticZone = when {
            score < CLEAR.maxScore      -> CLEAR
            score < SUSPICIOUS.maxScore -> SUSPICIOUS
            score < DETECTED.maxScore   -> DETECTED
            else                        -> STRONG
        }
    }
}

data class MagneticState(
    val available: Boolean = true,
    val isScanning: Boolean = false,
    val isCalibrating: Boolean = false,
    val calibrationProgress: Float = 0f,
    val baselineMagnitude: Double = 50.0,
    val baselineNoise: Double = 1.0,

    val currentMagnitude: Double = 0.0,
    val staticDeviation: Double = 0.0,
    val acEnergy: Double = 0.0,
    val anomalyScore: Float = 0f,
    val zone: MagneticZone = MagneticZone.CLEAR
)
