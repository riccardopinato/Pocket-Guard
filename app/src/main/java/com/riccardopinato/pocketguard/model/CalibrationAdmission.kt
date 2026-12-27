package com.riccardopinato.pocketguard.model

/** Prevents a calibration request from replacing protection without disarm. */
internal class CalibrationAdmission {
    enum class Decision { REJECT_ACTIVE, REJECT_UNVERIFIED, RESTORE_PROTECTION, CALIBRATE }

    // Set synchronously on the service main thread before arming can suspend.
    // Never reopen calibration admission in an instance pending stopSelf();
    // a new, disarmed service instance starts with a fresh fence.
    var protectionRequested: Boolean = false
        private set

    fun recordProtectionRequest() {
        protectionRequested = true
    }

    fun afterPersistedRead(armed: Boolean?): Decision = when {
        protectionRequested -> Decision.REJECT_ACTIVE
        armed == null -> Decision.REJECT_UNVERIFIED
        armed -> Decision.RESTORE_PROTECTION
        else -> Decision.CALIBRATE
    }

    companion object {
        fun canRequest(armed: Boolean, state: GuardState): Boolean =
            !armed && state == GuardState.DISARMED
    }
}
