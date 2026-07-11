package com.examguard.signalscanner.scanner

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BleTargetMatcherTest {
    @Test
    fun exactAddressMatchWorksForUnknownBle() {
        assertTrue(
            BleTargetMatcher.matches(
                targetAddress = "AA:BB:CC:DD:EE:FF",
                targetName = "<未知蓝牙>",
                targetAdvertisement = "02 01 06 03 03 AA FE",
                candidateAddress = "aa:bb:cc:dd:ee:ff",
                candidateName = "",
                candidateAdvertisement = ""
            )
        )
    }

    @Test
    fun unknownBleCanFallbackToSimilarAdvertisementWhenAddressRotates() {
        assertTrue(
            BleTargetMatcher.matches(
                targetAddress = "AA:BB:CC:DD:EE:FF",
                targetName = "<未知蓝牙>",
                targetAdvertisement = "02 01 06 1A FF 4C 00 02 15 10 20 30 40 50 60",
                candidateAddress = "11:22:33:44:55:66",
                candidateName = "",
                candidateAdvertisement = "02 01 06 1A FF 4C 00 02 15 10 20 30 40 50 61"
            )
        )
    }

    @Test
    fun unrelatedUnknownBleDoesNotMatch() {
        assertFalse(
            BleTargetMatcher.matches(
                targetAddress = "AA:BB:CC:DD:EE:FF",
                targetName = "<未知蓝牙>",
                targetAdvertisement = "02 01 06 1A FF 4C 00 02 15 10 20 30 40 50 60",
                candidateAddress = "11:22:33:44:55:66",
                candidateName = "",
                candidateAdvertisement = "02 01 05 09 09 99 88 77 66 55 44 33 22 11 00"
            )
        )
    }
}
