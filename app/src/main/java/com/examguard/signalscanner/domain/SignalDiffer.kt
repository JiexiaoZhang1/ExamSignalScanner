package com.examguard.signalscanner.domain

import com.examguard.signalscanner.data.BleRecordEntity
import com.examguard.signalscanner.data.WifiRecordEntity

class SignalDiffer(
    private val strongerThresholdDb: Int = 15
) {
    fun diffWifi(
        sessionId: Long,
        previous: List<WifiRecordEntity>,
        current: List<WifiSignalAggregate>
    ): List<WifiRecordEntity> {
        val previousByKey = previous.associateBy { it.key }
        val currentByKey = current.associateBy { it.key }
        val rows = mutableListOf<WifiRecordEntity>()

        current.forEach { item ->
            val old = previousByKey[item.key]
            val flags = mutableListOf<String>()
            if (old == null) flags += FlagText.NEW
            if (old != null && item.rssiMax - old.rssiMax >= strongerThresholdDb) flags += FlagText.STRONGER
            if (looksLikePersonalHotspot(item.ssid, item.bssid, item.capabilities)) flags += FlagText.HOTSPOT
            rows += item.toEntity(sessionId, present = true, flags = flags)
        }

        previous.filter { it.present && it.key !in currentByKey }.forEach { old ->
            rows += old.copy(
                id = 0,
                sessionId = sessionId,
                present = false,
                flags = FlagText.DISAPPEARED
            )
        }
        return rows.sortedWith(compareByDescending<WifiRecordEntity> { it.flags.isNotBlank() }.thenByDescending { it.rssiMax })
    }

    fun diffBle(
        sessionId: Long,
        previous: List<BleRecordEntity>,
        current: List<BleSignalAggregate>
    ): List<BleRecordEntity> {
        val previousByAddress = previous.associateBy { it.address.lowercase() }
        val currentByAddress = current.associateBy { it.address.lowercase() }
        val rows = mutableListOf<BleRecordEntity>()

        current.forEach { item ->
            val old = previousByAddress[item.address.lowercase()]
            val flags = mutableListOf<String>()
            if (old == null) flags += FlagText.NEW
            if (old != null && item.rssiMax - old.rssiMax >= strongerThresholdDb) flags += FlagText.STRONGER
            if (looksLikeSuspiciousBle(item.name, item.advertisement, item.rssiMax)) flags += FlagText.SUSPICIOUS_BLE
            rows += item.toEntity(sessionId, present = true, flags = flags)
        }

        previous.filter { it.present && it.address.lowercase() !in currentByAddress }.forEach { old ->
            rows += old.copy(
                id = 0,
                sessionId = sessionId,
                present = false,
                flags = FlagText.DISAPPEARED
            )
        }
        return rows.sortedWith(compareByDescending<BleRecordEntity> { it.flags.isNotBlank() }.thenByDescending { it.rssiMax })
    }

    fun looksLikePersonalHotspot(ssid: String, bssid: String, capabilities: String): Boolean {
        val lower = "$ssid $bssid $capabilities".lowercase()
        val nameHit = hotspotNames.any { lower.contains(it) }
        val locallyAdministeredMac = bssid.split(":").firstOrNull()?.let { first ->
            runCatching { first.toInt(16) and 0x02 == 0x02 }.getOrDefault(false)
        } ?: false
        return nameHit || locallyAdministeredMac
    }

    fun looksLikeSuspiciousBle(name: String, advertisement: String, rssiMax: Int): Boolean {
        val lower = "$name $advertisement".lowercase()
        val nameHit = suspiciousBleNames.any { lower.contains(it) }
        val strongUnknown = name.startsWith("<未知") && rssiMax >= -55
        return nameHit || strongUnknown
    }

    private fun WifiSignalAggregate.toEntity(
        sessionId: Long,
        present: Boolean,
        flags: List<String>
    ): WifiRecordEntity = WifiRecordEntity(
        sessionId = sessionId,
        key = key,
        ssid = ssid,
        bssid = bssid,
        rssiAvg = rssiAvg,
        rssiMax = rssiMax,
        rssiMin = rssiMin,
        frequency = frequency,
        capabilities = capabilities,
        firstSeenAt = firstSeenAt,
        lastSeenAt = lastSeenAt,
        sampleCount = sampleCount,
        present = present,
        flags = flags.joinToString("|")
    )

    private fun BleSignalAggregate.toEntity(
        sessionId: Long,
        present: Boolean,
        flags: List<String>
    ): BleRecordEntity = BleRecordEntity(
        sessionId = sessionId,
        address = address,
        name = name,
        rssiAvg = rssiAvg,
        rssiMax = rssiMax,
        rssiMin = rssiMin,
        advertisement = advertisement,
        firstSeenAt = firstSeenAt,
        lastSeenAt = lastSeenAt,
        sampleCount = sampleCount,
        present = present,
        flags = flags.joinToString("|")
    )

    companion object {
        private val hotspotNames = listOf(
            "iphone",
            "ipad",
            "androidap",
            "android",
            "redmi",
            "xiaomi",
            "mi ",
            "huawei",
            "honor",
            "galaxy",
            "samsung",
            "oppo",
            "vivo",
            "realme",
            "oneplus",
            "pixel",
            "手机",
            "热点",
            "hotspot"
        )

        private val suspiciousBleNames = listOf(
            "airpods",
            "ear",
            "buds",
            "headset",
            "headphone",
            "glass",
            "camera",
            "cam",
            "dv",
            "watch",
            "mi band",
            "huawei",
            "galaxy",
            "redmi",
            "xiaomi",
            "oppo",
            "vivo",
            "耳机",
            "眼镜",
            "摄像",
            "手表"
        )
    }
}
