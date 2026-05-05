package com.examguard.app.domain.signal

import java.util.ArrayDeque

/**
 * Sliding-window moving average. Applied AFTER the Kalman filter to
 * further suppress UI jitter without adding noticeable lag.
 */
class MovingAverage(private val windowSize: Int = 5) {
    private val window = ArrayDeque<Double>(windowSize)
    private var sum: Double = 0.0

    fun add(value: Double): Double {
        if (window.size == windowSize) sum -= window.removeFirst()
        window.addLast(value)
        sum += value
        return sum / window.size
    }

    fun average(): Double = if (window.isEmpty()) 0.0 else sum / window.size
    fun isReady(): Boolean = window.size >= windowSize
    fun reset() { window.clear(); sum = 0.0 }
}
