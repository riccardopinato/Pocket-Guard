package com.riccardopinato.pocketguard.model

/** Describes available evidence only. Never changes the active detection thresholds. */
enum class SensitivityEvidence {
    REQUIRED_SENSORS_UNAVAILABLE,
    CALIBRATION_UNAVAILABLE,
    SAVED_PROFILE
}

object SensitivityAdvice {
    fun evidence(
        mode: GuardMode,
        capabilities: SensorCapabilities,
        profile: CalibrationProfile?
    ): SensitivityEvidence = when {
        !capabilities.canRun(mode) -> SensitivityEvidence.REQUIRED_SENSORS_UNAVAILABLE
        profile == null || profile.mode != mode || profile.sampleCount <= 0 ||
            !profile.motionNoise.isFinite() || profile.motionNoise < 0f ||
            !profile.rotationNoise.isFinite() || profile.rotationNoise < 0f ||
            !profile.enterLux.isFinite() || !profile.exitLux.isFinite() ||
            profile.enterLux < 0f || profile.exitLux <= profile.enterLux ->
            SensitivityEvidence.CALIBRATION_UNAVAILABLE
        else -> SensitivityEvidence.SAVED_PROFILE
    }
}
