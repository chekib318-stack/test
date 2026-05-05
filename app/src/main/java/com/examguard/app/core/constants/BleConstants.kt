package com.examguard.app.core.constants

object BleConstants {
    const val SCAN_RESTART_INTERVAL_MS = 5 * 60 * 1000L
    const val MIN_RSSI = -95
    const val NOTIF_CHANNEL_ID = "examguard_scan_channel"
    const val NOTIF_CHANNEL_NAME = "ExamGuard Scanner"
    const val NOTIF_ID = 1001
    const val UI_REFRESH_INTERVAL_MS = 250L
    const val DEVICE_TIMEOUT_MS = 15_000L
}
