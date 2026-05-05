package com.examguard.app.data.repository

import android.util.Log
import com.examguard.app.core.constants.BleConstants
import com.examguard.app.data.ble.BleScanner
import com.examguard.app.domain.model.DetectedDevice
import com.examguard.app.domain.model.ProximityZone
import com.examguard.app.domain.repository.DeviceRepository
import com.examguard.app.domain.signal.DistanceEstimator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeviceRepositoryImpl @Inject constructor(
    private val bleScanner: BleScanner
) : DeviceRepository {

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    private data class TrackerEntry(
        val estimator: DistanceEstimator,
        var firstSeenMs: Long,
        var lastSeenMs: Long,
        var name: String?,
        val rssiHistory: ArrayDeque<Double> = ArrayDeque(),
        val distanceHistory: ArrayDeque<Double> = ArrayDeque(),
        val angleDegrees: Float,
        var lastRawRssi: Int = -100,
        var lastDistance: Double = 10.0
    )

    private val trackers = ConcurrentHashMap<String, TrackerEntry>()

    private val _devices = MutableStateFlow<List<DetectedDevice>>(emptyList())
    override val devices: StateFlow<List<DetectedDevice>> = _devices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    override val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private var scanJob: Job? = null
    private var publishJob: Job? = null
    private var cleanupJob: Job? = null

    private var environmentalFactor: Double = DistanceEstimator.DEFAULT_PATH_LOSS_EXPONENT

    override fun startTracking() {
        if (_isScanning.value) return
        _isScanning.value = true

        scanJob = bleScanner.scan()
            .onEach { result ->
                val entry = trackers.getOrPut(result.address) {
                    TrackerEntry(
                        estimator = DistanceEstimator(
                            txPower = result.txPower ?: DistanceEstimator.DEFAULT_TX_POWER,
                            environmentalFactor = environmentalFactor
                        ),
                        firstSeenMs = result.timestampMs,
                        lastSeenMs = result.timestampMs,
                        name = result.name,
                        angleDegrees = DetectedDevice.pseudoAngleFromAddress(result.address)
                    )
                }

                entry.lastSeenMs = result.timestampMs
                if (!result.name.isNullOrBlank()) entry.name = result.name
                entry.lastRawRssi = result.rssi

                val distance = entry.estimator.update(result.rssi) ?: return@onEach
                entry.lastDistance = distance
                pushHistory(entry.rssiHistory, entry.estimator.smoothedRssi)
                pushHistory(entry.distanceHistory, distance)
            }
            .launchIn(scope)

        publishJob = scope.launch {
            while (_isScanning.value) {
                delay(BleConstants.UI_REFRESH_INTERVAL_MS)
                publishSnapshot()
            }
        }

        cleanupJob = scope.launch {
            while (_isScanning.value) {
                delay(2_000L)
                val now = System.currentTimeMillis()
                val removed = trackers.entries
                    .filter { now - it.value.lastSeenMs > BleConstants.DEVICE_TIMEOUT_MS }
                    .map { it.key }
                removed.forEach { trackers.remove(it) }
                if (removed.isNotEmpty()) Log.d(TAG, "Pruned ${removed.size} stale devices")
            }
        }
    }

    override fun stopTracking() {
        _isScanning.value = false
        scanJob?.cancel(); publishJob?.cancel(); cleanupJob?.cancel()
        scanJob = null; publishJob = null; cleanupJob = null
    }

    override fun clearDevices() {
        trackers.clear()
        _devices.value = emptyList()
    }

    override fun setEnvironmentalFactor(n: Double) {
        environmentalFactor = n.coerceIn(1.5, 5.0)
        trackers.values.forEach { it.estimator.environmentalFactor = environmentalFactor }
    }

    private fun pushHistory(history: ArrayDeque<Double>, value: Double) {
        if (history.size >= MAX_HISTORY) history.removeFirst()
        history.addLast(value)
    }

    private fun publishSnapshot() {
        val snapshot = trackers.map { (address, entry) ->
            DetectedDevice(
                address = address,
                name = entry.name,
                rawRssi = entry.lastRawRssi,
                smoothedRssi = entry.estimator.smoothedRssi,
                distance = entry.lastDistance,
                zone = ProximityZone.fromDistance(entry.lastDistance),
                firstSeenMs = entry.firstSeenMs,
                lastSeenMs = entry.lastSeenMs,
                rssiHistory = entry.rssiHistory.toList(),
                distanceHistory = entry.distanceHistory.toList(),
                angleDegrees = entry.angleDegrees
            )
        }.sortedBy { it.distance }
        _devices.value = snapshot
    }

    companion object {
        private const val TAG = "DeviceRepository"
        private const val MAX_HISTORY = 60
    }
}
