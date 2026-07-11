package com.examguard.signalscanner.domain

data class WifiSignalAggregate(
    val key: String,
    val ssid: String,
    val bssid: String,
    val rssiAvg: Int,
    val rssiMax: Int,
    val rssiMin: Int,
    val frequency: Int,
    val capabilities: String,
    val firstSeenAt: Long,
    val lastSeenAt: Long,
    val sampleCount: Int
)

data class BleSignalAggregate(
    val address: String,
    val name: String,
    val rssiAvg: Int,
    val rssiMax: Int,
    val rssiMin: Int,
    val advertisement: String,
    val firstSeenAt: Long,
    val lastSeenAt: Long,
    val sampleCount: Int
)

data class SignalSample(
    val rssi: Int,
    val seenAt: Long
)

object FlagText {
    const val NEW = "新增"
    const val DISAPPEARED = "消失"
    const val STRONGER = "信号增强"
    const val HOTSPOT = "疑似个人热点"
    const val SUSPICIOUS_BLE = "可疑蓝牙"
}
