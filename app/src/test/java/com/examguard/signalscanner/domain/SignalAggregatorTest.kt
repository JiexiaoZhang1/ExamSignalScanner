package com.examguard.signalscanner.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SignalAggregatorTest {
    @Test
    fun wifiSamplesInOneWindowAreAggregated() {
        val aggregator = SignalAggregator()

        aggregator.addWifi("ExamRoom", "AA:BB:CC:DD:EE:FF", -70, 2412, "[WPA2]", 1000)
        aggregator.addWifi("ExamRoom", "AA:BB:CC:DD:EE:FF", -50, 2412, "[WPA2]", 1200)
        aggregator.addWifi("Other", "11:22:33:44:55:66", -80, 5180, "[WPA2]", 1300)

        val results = aggregator.wifiResults()
        val examRoom = results.first { it.ssid == "ExamRoom" }

        assertEquals(2, results.size)
        assertEquals(2, examRoom.sampleCount)
        assertEquals(-60, examRoom.rssiAvg)
        assertEquals(-50, examRoom.rssiMax)
        assertEquals(-70, examRoom.rssiMin)
    }

    @Test
    fun bleSamplesInOneWindowAreAggregated() {
        val aggregator = SignalAggregator()

        aggregator.addBle("AA:AA:AA:AA:AA:AA", "AirPods", -72, "01 02", 1000)
        aggregator.addBle("AA:AA:AA:AA:AA:AA", "AirPods", -52, "01 02", 1100)

        val result = aggregator.bleResults().single()

        assertEquals(2, result.sampleCount)
        assertEquals(-62, result.rssiAvg)
        assertEquals(-52, result.rssiMax)
        assertEquals(-72, result.rssiMin)
    }
}
