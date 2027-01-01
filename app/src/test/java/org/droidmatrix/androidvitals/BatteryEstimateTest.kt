package org.droidmatrix.androidvitals

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BatteryEstimateTest {
    @Test fun projectsChargeAgainstAverageDraw() {
        assertEquals(720L, BatteryEstimate.projectMinutes(6_000_000L, listOf(400_000L, 500_000L, 600_000L)))
    }
    @Test fun rejectsMissingOrImplausibleReadings() {
        assertNull(BatteryEstimate.projectMinutes(0, listOf(500_000L, 500_000L, 500_000L)))
        assertNull(BatteryEstimate.projectMinutes(6_000_000L, listOf(500_000L)))
        assertNull(BatteryEstimate.projectMinutes(6_000_000L, listOf(500_000L, 0L, 500_000L)))
        assertNull(BatteryEstimate.projectMinutes(6_000_000L, listOf(-1L, -1L, -1L)))
    }
}
