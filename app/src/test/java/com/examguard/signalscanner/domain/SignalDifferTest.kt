package com.examguard.signalscanner.domain

import com.examguard.signalscanner.data.BleRecordEntity
import com.examguard.signalscanner.data.WifiRecordEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SignalDifferTest {
    private val differ = SignalDiffer()

    @Test
    fun wifiDiffMarksNewDisappearedAndStronger() {
        val previous = listOf(
            wifi(sessionId = 1, key = "old", ssid = "OldWifi", rssiMax = -60),
            wifi(sessionId = 1, key = "same", ssid = "SameWifi", rssiMax = -80)
        )
        val current = listOf(
            WifiSignalAggregate("same", "SameWifi", "AA:00:00:00:00:01", -60, -60, -64, 2412, "[WPA2]", 1, 2, 2),
            WifiSignalAggregate("new", "iPhone", "02:00:00:00:00:02", -45, -45, -50, 2412, "[WPA2]", 1, 2, 2)
        )

        val rows = differ.diffWifi(sessionId = 2, previous = previous, current = current)

        assertTrue(rows.first { it.key == "same" }.flags.contains(FlagText.STRONGER))
        assertTrue(rows.first { it.key == "new" }.flags.contains(FlagText.NEW))
        assertTrue(rows.first { it.key == "new" }.flags.contains(FlagText.HOTSPOT))
        assertEquals(false, rows.first { it.key == "old" }.present)
        assertEquals(FlagText.DISAPPEARED, rows.first { it.key == "old" }.flags)
    }

    @Test
    fun bleDiffMarksSuspiciousDevices() {
        val current = listOf(
            BleSignalAggregate("AA:AA:AA:AA:AA:AA", "Camera DV", -48, -48, -48, "01 02", 1, 2, 1)
        )

        val rows = differ.diffBle(sessionId = 2, previous = emptyList(), current = current)

        assertTrue(rows.single().flags.contains(FlagText.NEW))
        assertTrue(rows.single().flags.contains(FlagText.SUSPICIOUS_BLE))
    }

    @Test
    fun roomsUseOnlyTheirOwnPreviousSessionInputs() {
        val room302Previous = listOf(wifi(sessionId = 1, key = "302-only", ssid = "302", rssiMax = -65))
        val room502Current = listOf(
            WifiSignalAggregate("502-only", "502", "AA:00:00:00:05:02", -50, -50, -54, 2412, "[WPA2]", 1, 2, 1)
        )

        val rows = differ.diffWifi(sessionId = 3, previous = room302Previous, current = room502Current)

        assertTrue(rows.any { it.key == "302-only" && it.flags == FlagText.DISAPPEARED })
        // Repository passes only same-room previous records, so this test documents why cross-room inputs must not be mixed.
        assertTrue(rows.any { it.key == "502-only" && it.flags.contains(FlagText.NEW) })
    }

    private fun wifi(sessionId: Long, key: String, ssid: String, rssiMax: Int): WifiRecordEntity {
        return WifiRecordEntity(
            sessionId = sessionId,
            key = key,
            ssid = ssid,
            bssid = "AA:00:00:00:00:00",
            rssiAvg = rssiMax,
            rssiMax = rssiMax,
            rssiMin = rssiMax,
            frequency = 2412,
            capabilities = "[WPA2]",
            firstSeenAt = 1,
            lastSeenAt = 2,
            sampleCount = 1,
            present = true,
            flags = ""
        )
    }

    @Suppress("unused")
    private fun ble(sessionId: Long, address: String, name: String, rssiMax: Int): BleRecordEntity {
        return BleRecordEntity(
            sessionId = sessionId,
            address = address,
            name = name,
            rssiAvg = rssiMax,
            rssiMax = rssiMax,
            rssiMin = rssiMax,
            advertisement = "",
            firstSeenAt = 1,
            lastSeenAt = 2,
            sampleCount = 1,
            present = true,
            flags = ""
        )
    }
}
