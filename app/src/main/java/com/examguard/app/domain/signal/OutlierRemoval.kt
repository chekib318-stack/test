package com.examguard.app.domain.signal

import java.util.ArrayDeque
import kotlin.math.abs

/**
 * Outlier detector using Modified Z-Score with Median Absolute Deviation (MAD).
 * MAD is robust against the very outliers we want to filter out — so a single
 * bad reading can't poison the detection threshold.
 */
class OutlierRemoval(
    private val historySize: Int = 10,
    private val threshold: Double = 3.5
) {
    private val history = ArrayDeque<Double>(historySize)

    fun accept(value: Double): Double? {
        if (history.size < 5) { push(value); return value }

        val median = history.sorted().let { s ->
            val n = s.size
            if (n % 2 == 0) (s[n / 2 - 1] + s[n / 2]) / 2.0 else s[n / 2]
        }

        val mad = history.map { abs(it - median) }.sorted().let { s ->
            val n = s.size
            if (n % 2 == 0) (s[n / 2 - 1] + s[n / 2]) / 2.0 else s[n / 2]
        }

        if (mad == 0.0) { push(value); return value }

        val modifiedZ = 0.6745 * (value - median) / mad
        return if (abs(modifiedZ) > threshold) null
        else { push(value); value }
    }

    private fun push(value: Double) {
        if (history.size == historySize) history.removeFirst()
        history.addLast(value)
    }

    fun reset() = history.clear()
}
