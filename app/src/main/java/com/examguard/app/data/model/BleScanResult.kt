package com.examguard.app.data.model

data class BleScanResult(
    val address: String,
    val name: String?,
    val rssi: Int,
    val txPower: Int?,
    val timestampMs: Long
)
