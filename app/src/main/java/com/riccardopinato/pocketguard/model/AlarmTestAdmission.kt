package com.riccardopinato.pocketguard.model

/** Test output may never own the service after a protection request. */
internal object AlarmTestAdmission {
    fun canStart(armed: Boolean, protectionRequested: Boolean): Boolean =
        !armed && !protectionRequested

    fun finish(startId: Int, protectionRequested: Boolean, stop: (Int) -> Unit) {
        // Keep the original Android startId: even if a newer command is
        // pending delivery, stopSelf(startId) cannot stop that newer start.
        if (!protectionRequested) stop(startId)
    }
}
