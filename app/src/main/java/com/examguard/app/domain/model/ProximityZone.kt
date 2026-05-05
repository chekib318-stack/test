package com.examguard.app.domain.model

enum class ProximityZone(
    val maxDistanceMeters: Double,
    val dangerLevel: Int
) {
    CRITICAL(1.0, 100),
    CLOSE(2.5, 75),
    MEDIUM(5.0, 45),
    FAR(10.0, 20),
    OUT_OF_RANGE(Double.MAX_VALUE, 5);

    companion object {
        fun fromDistance(d: Double): ProximityZone = when {
            d < CRITICAL.maxDistanceMeters -> CRITICAL
            d < CLOSE.maxDistanceMeters    -> CLOSE
            d < MEDIUM.maxDistanceMeters   -> MEDIUM
            d < FAR.maxDistanceMeters      -> FAR
            else                           -> OUT_OF_RANGE
        }
    }
}
