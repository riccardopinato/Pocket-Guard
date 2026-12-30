package com.riccardopinato.pocketguard.model

import org.junit.Assert.*
import org.junit.Test

class AlarmTestAdmissionTest {
    @Test
    fun disarmedTestCanStartAndFinishWithItsOwnStartId() {
        assertTrue(AlarmTestAdmission.canStart(false, false))
        val stops = mutableListOf<Int>()
        AlarmTestAdmission.finish(12, false) { stops.add(it) }
        assertEquals(listOf(12), stops)
    }

    @Test
    fun restoredPersistedArmNeverAdmitsTest() {
        assertFalse(AlarmTestAdmission.canStart(true, false))
        assertFalse(AlarmTestAdmission.canStart(true, true))
    }

    @Test
    fun protectionRequestFencesDelayedReadOfFalsePersistedArmedState() {
        val fence = CalibrationAdmission()
        assertTrue(AlarmTestAdmission.canStart(false, fence.protectionRequested))
        // START arrives while the test's DataStore read is suspended.
        fence.recordProtectionRequest()
        assertFalse(AlarmTestAdmission.canStart(false, fence.protectionRequested))
    }

    @Test
    fun staleTestCompletionCannotStopProtectionEvenBeforeArmedWrite() {
        val fence = CalibrationAdmission()
        val stops = mutableListOf<Int>()
        assertTrue(AlarmTestAdmission.canStart(false, fence.protectionRequested))
        fence.recordProtectionRequest()
        AlarmTestAdmission.finish(12, fence.protectionRequested) { stops.add(it) }
        assertTrue(stops.isEmpty())
    }

    @Test
    fun delayedTestCompletionNeverUsesLaterStartId() {
        val stops = mutableListOf<Int>()
        val testStartId = 12
        val laterCommandId = 13
        AlarmTestAdmission.finish(testStartId, false) { stops.add(it) }
        assertEquals(listOf(testStartId), stops)
        assertFalse(stops.contains(laterCommandId))
    }
}
