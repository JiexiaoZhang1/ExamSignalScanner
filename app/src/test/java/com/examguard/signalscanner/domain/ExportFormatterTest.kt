package com.examguard.signalscanner.domain

import com.examguard.signalscanner.data.BleRecordEntity
import com.examguard.signalscanner.data.ExamRoomEntity
import com.examguard.signalscanner.data.ScanSessionEntity
import com.examguard.signalscanner.data.WifiRecordEntity
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportFormatterTest {
    @Test
    fun csvAndJsonContainExpectedRecords() {
        val formatter = ExportFormatter()
        val rooms = listOf(ExamRoomEntity(1, "302", 1000, 2000))
        val sessions = listOf(ScanSessionEntity(10, 1, 1000, 2000, "Test Phone"))
        val wifi = mapOf(
            10L to listOf(
                WifiRecordEntity(
                    sessionId = 10,
                    key = "wifi",
                    ssid = "iPhone",
                    bssid = "02:00:00:00:00:00",
                    rssiAvg = -40,
                    rssiMax = -38,
                    rssiMin = -42,
                    frequency = 2412,
                    capabilities = "[WPA2]",
                    firstSeenAt = 1000,
                    lastSeenAt = 2000,
                    sampleCount = 2,
                    present = true,
                    flags = FlagText.HOTSPOT
                )
            )
        )
        val ble = mapOf(
            10L to listOf(
                BleRecordEntity(
                    sessionId = 10,
                    address = "AA:AA:AA:AA:AA:AA",
                    name = "AirPods",
                    rssiAvg = -55,
                    rssiMax = -50,
                    rssiMin = -60,
                    advertisement = "01 02",
                    firstSeenAt = 1000,
                    lastSeenAt = 2000,
                    sampleCount = 2,
                    present = true,
                    flags = FlagText.SUSPICIOUS_BLE
                )
            )
        )

        val csv = formatter.csv(rooms, sessions, wifi, ble)
        val json = formatter.json(rooms, sessions, wifi, ble)

        assertTrue(csv.contains("\"302\""))
        assertTrue(csv.contains("\"iPhone\""))
        assertTrue(csv.contains("\"AirPods\""))
        assertTrue(json.contains("\"rooms\""))
        assertTrue(json.contains("\"疑似个人热点\""))
        assertTrue(json.contains("\"可疑蓝牙\""))
    }
}
