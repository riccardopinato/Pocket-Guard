package com.riccardopinato.pocketguard.model

import com.riccardopinato.pocketguard.model.CalibrationAdmission.Decision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CalibrationAdmissionTest {
    @Test
    fun bothHomeCalibrationActionsUseTheSameExistingAdmissionGuard() {
        val home = listOf(
            File("src/main/java/com/riccardopinato/pocketguard/ui/HomeScreen.kt"),
            File("app/src/main/java/com/riccardopinato/pocketguard/ui/HomeScreen.kt")
        ).first { it.isFile }.readText()
        assertTrue(home.contains("val canCalibrate = compatible && CalibrationAdmission.canRequest(armed, state)"))
        assertTrue(home.contains("enabled = canCalibrate,"))
        assertTrue(home.contains("if (calibration == null && canCalibrate)"))
        assertTrue(home.contains("Calibrazione dei sensori a protezione disattivata"))
        // Existing policy remains the sole admission authority.
        for (state in GuardState.entries) {
            assertFalse(CalibrationAdmission.canRequest(true, state))
            assertEquals(state == GuardState.DISARMED, CalibrationAdmission.canRequest(false, state))
        }
    }

    @Test
    fun onlySafelyDisarmedUiCanRequestCalibration() {
        for (state in GuardState.entries) {
            assertFalse(CalibrationAdmission.canRequest(true, state))
            assertEquals(state == GuardState.DISARMED, CalibrationAdmission.canRequest(false, state))
        }
        assertTrue(CalibrationAdmission.canRequest(false, GuardState.DISARMED))
    }

    @Test
    fun coldServiceWithPersistedProtectionRestoresInsteadOfCalibrating() {
        val admission = CalibrationAdmission()
        assertEquals(Decision.RESTORE_PROTECTION, admission.afterPersistedRead(true))
        assertEquals(Decision.CALIBRATE, admission.afterPersistedRead(false))
        assertEquals(Decision.REJECT_UNVERIFIED, admission.afterPersistedRead(null))
    }

    @Test
    fun armingDuringStorageReadRejectsEvenAnOlderUnarmedSnapshot() {
        val admission = CalibrationAdmission()
        admission.recordProtectionRequest()
        assertTrue(admission.protectionRequested)
        assertEquals(Decision.REJECT_ACTIVE, admission.afterPersistedRead(false))
        assertEquals(Decision.REJECT_ACTIVE, admission.afterPersistedRead(true))
        assertEquals(Decision.REJECT_ACTIVE, admission.afterPersistedRead(null))
    }

    @Test
    fun freshInstanceAllowsCalibrationAfterAuthenticatedStopAndDisposal() {
        val stopping = CalibrationAdmission().apply { recordProtectionRequest() }
        assertEquals(Decision.REJECT_ACTIVE, stopping.afterPersistedRead(false))
        assertEquals(Decision.CALIBRATE, CalibrationAdmission().afterPersistedRead(false))
    }
}
