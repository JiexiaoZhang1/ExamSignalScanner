package com.examguard.signalscanner.domain

import kotlin.math.roundToInt

class SignalAggregator {
    private val wifi = linkedMapOf<String, MutableWifiAggregate>()
    private val ble = linkedMapOf<String, MutableBleAggregate>()

    fun addWifi(
        ssid: String,
        bssid: String,
        rssi: Int,
        frequency: Int,
        capabilities: String,
        seenAt: Long
    ) {
        val cleanSsid = ssid.ifBlank { "<隐藏SSID>" }
        val key = wifiKey(cleanSsid, bssid)
        val item = wifi.getOrPut(key) {
            MutableWifiAggregate(
                key = key,
                ssid = cleanSsid,
                bssid = bssid,
                frequency = frequency,
                capabilities = capabilities,
                firstSeenAt = seenAt
            )
        }
        item.add(rssi, frequency, capabilities, seenAt)
    }

    fun addBle(
        address: String,
        name: String,
        rssi: Int,
        advertisement: String,
        seenAt: Long
    ) {
        val item = ble.getOrPut(address.lowercase()) {
            MutableBleAggregate(
                address = address,
                name = name.ifBlank { "<未知蓝牙>" },
                advertisement = advertisement,
                firstSeenAt = seenAt
            )
        }
        item.add(name.ifBlank { item.name }, rssi, advertisement, seenAt)
    }

    fun wifiResults(): List<WifiSignalAggregate> = wifi.values.map { it.toImmutable() }

    fun bleResults(): List<BleSignalAggregate> = ble.values.map { it.toImmutable() }

    companion object {
        fun wifiKey(ssid: String, bssid: String): String {
            return bssid.takeIf { it.isNotBlank() && it != "02:00:00:00:00:00" }
                ?.lowercase()
                ?: "ssid:${ssid.lowercase()}"
        }
    }
}

private class MutableWifiAggregate(
    val key: String,
    val ssid: String,
    val bssid: String,
    var frequency: Int,
    var capabilities: String,
    val firstSeenAt: Long
) {
    private var sum = 0
    private var count = 0
    private var max = Int.MIN_VALUE
    private var min = Int.MAX_VALUE
    private var lastSeenAt = firstSeenAt

    fun add(rssi: Int, latestFrequency: Int, latestCapabilities: String, seenAt: Long) {
        sum += rssi
        count += 1
        max = maxOf(max, rssi)
        min = minOf(min, rssi)
        frequency = latestFrequency
        capabilities = latestCapabilities
        lastSeenAt = maxOf(lastSeenAt, seenAt)
    }

    fun toImmutable(): WifiSignalAggregate = WifiSignalAggregate(
        key = key,
        ssid = ssid,
        bssid = bssid,
        rssiAvg = (sum.toDouble() / count).roundToInt(),
        rssiMax = max,
        rssiMin = min,
        frequency = frequency,
        capabilities = capabilities,
        firstSeenAt = firstSeenAt,
        lastSeenAt = lastSeenAt,
        sampleCount = count
    )
}

private class MutableBleAggregate(
    val address: String,
    var name: String,
    var advertisement: String,
    val firstSeenAt: Long
) {
    private var sum = 0
    private var count = 0
    private var max = Int.MIN_VALUE
    private var min = Int.MAX_VALUE
    private var lastSeenAt = firstSeenAt

    fun add(latestName: String, rssi: Int, latestAdvertisement: String, seenAt: Long) {
        if (name.startsWith("<") && latestName.isNotBlank()) name = latestName
        if (latestAdvertisement.isNotBlank()) advertisement = latestAdvertisement
        sum += rssi
        count += 1
        max = maxOf(max, rssi)
        min = minOf(min, rssi)
        lastSeenAt = maxOf(lastSeenAt, seenAt)
    }

    fun toImmutable(): BleSignalAggregate = BleSignalAggregate(
        address = address,
        name = name,
        rssiAvg = (sum.toDouble() / count).roundToInt(),
        rssiMax = max,
        rssiMin = min,
        advertisement = advertisement,
        firstSeenAt = firstSeenAt,
        lastSeenAt = lastSeenAt,
        sampleCount = count
    )
}
