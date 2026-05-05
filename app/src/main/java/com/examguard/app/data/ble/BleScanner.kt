package com.examguard.app.data.ble

import com.examguard.app.data.model.BleScanResult
import kotlinx.coroutines.flow.Flow

interface BleScanner {
    fun isBluetoothReady(): Boolean
    fun scan(): Flow<BleScanResult>
}
