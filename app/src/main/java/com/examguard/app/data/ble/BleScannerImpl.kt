package com.examguard.app.data.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.util.Log
import com.examguard.app.core.constants.BleConstants
import com.examguard.app.data.model.BleScanResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BleScannerImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : BleScanner {

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager

    private val bluetoothAdapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter

    override fun isBluetoothReady(): Boolean = bluetoothAdapter?.isEnabled == true

    @SuppressLint("MissingPermission")
    override fun scan(): Flow<BleScanResult> = callbackFlow {
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) { close(); return@callbackFlow }

        val scanner = adapter.bluetoothLeScanner
        if (scanner == null) { close(); return@callbackFlow }

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES)
            .setMatchMode(ScanSettings.MATCH_MODE_AGGRESSIVE)
            .setNumOfMatches(ScanSettings.MATCH_NUM_MAX_ADVERTISEMENT)
            .setReportDelay(0L)
            .build()

        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) { handle(result) }
            override fun onBatchScanResults(results: MutableList<ScanResult>) {
                results.forEach { handle(it) }
            }
            override fun onScanFailed(errorCode: Int) {
                Log.e(TAG, "Scan failed: $errorCode")
            }
            private fun handle(result: ScanResult) {
                if (result.rssi < BleConstants.MIN_RSSI) return
                val device = result.device
                val name = try {
                    result.scanRecord?.deviceName ?: device.name
                } catch (e: SecurityException) { null }
                val address = try { device.address } catch (e: SecurityException) { return }
                if (address.isNullOrBlank()) return
                val txPower = result.scanRecord?.txPowerLevel?.takeIf { it != Int.MIN_VALUE }
                trySend(BleScanResult(address, name, result.rssi, txPower, System.currentTimeMillis()))
            }
        }

        try {
            scanner.startScan(null, settings, callback)
        } catch (e: SecurityException) { close(e); return@callbackFlow }
          catch (e: Exception) { close(e); return@callbackFlow }

        val restartScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val restartJob: Job = restartScope.launch {
            while (true) {
                delay(BleConstants.SCAN_RESTART_INTERVAL_MS)
                try {
                    scanner.stopScan(callback); delay(400)
                    scanner.startScan(null, settings, callback)
                } catch (e: SecurityException) { break }
                  catch (e: Exception) { Log.w(TAG, "Restart error", e) }
            }
        }

        awaitClose {
            restartJob.cancel()
            try { scanner.stopScan(callback) } catch (_: Exception) {}
        }
    }

    companion object { private const val TAG = "BleScannerImpl" }
}
