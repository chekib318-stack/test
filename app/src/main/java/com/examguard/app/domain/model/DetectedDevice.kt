package com.examguard.app.domain.model

import kotlin.math.abs

data class DetectedDevice(
    val address: String,
    val name: String?,
    val rawRssi: Int,
    val smoothedRssi: Double,
    val distance: Double,
    val zone: ProximityZone,
    val firstSeenMs: Long,
    val lastSeenMs: Long,
    val rssiHistory: List<Double>,
    val distanceHistory: List<Double>,
    val angleDegrees: Float
) {
    val displayName: String get() = name?.takeIf { it.isNotBlank() } ?: "Unknown Device"
    val isStale: Boolean get() = System.currentTimeMillis() - lastSeenMs > STALE_THRESHOLD_MS

    companion object {
        const val STALE_THRESHOLD_MS = 8_000L
        fun pseudoAngleFromAddress(address: String): Float {
            val hash = address.filter { it.isLetterOrDigit() }.hashCode()
            return (abs(hash) % 360).toFloat()
        }
    }
}
