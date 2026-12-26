package com.riccardopinato.pocketguard.model

import org.junit.Assert.assertEquals
import org.junit.Test

class SensitivityAdviceTest {
    private val capability = SensorCapabilities(true, true, true, true, false, false, false, false, false)
    private val profile = CalibrationProfile(GuardMode.POCKET, 0, 3f, 10f, 0.1f, 0.2f, 12, true, true)

    @Test fun missingRequiredSensorTakesPrecedenceOverCalibration() {
        assertEquals(SensitivityEvidence.REQUIRED_SENSORS_UNAVAILABLE,
            SensitivityAdvice.evidence(GuardMode.POCKET, capability.copy(hasProximity = false), profile))
        assertEquals(SensitivityEvidence.REQUIRED_SENSORS_UNAVAILABLE,
            SensitivityAdvice.evidence(GuardMode.BAG, capability.copy(hasAccelerometer = false), null))
    }

    @Test fun missingOptionalSensorsDoNotBlockBagGuidance() {
        assertEquals(SensitivityEvidence.SAVED_PROFILE,
            SensitivityAdvice.evidence(GuardMode.BAG,
                capability.copy(hasProximity = false, hasLight = false, hasGyroscope = false),
                profile.copy(mode = GuardMode.BAG, hasLightData = false, hasGyroscopeData = false)))
    }

    @Test fun noProfileWrongModeOrEmptySamplesAreNotEvidence() {
        listOf(null, profile.copy(mode = GuardMode.BAG), profile.copy(sampleCount = 0)).forEach {
            assertEquals(SensitivityEvidence.CALIBRATION_UNAVAILABLE,
                SensitivityAdvice.evidence(GuardMode.POCKET, capability, it))
        }
    }

    @Test fun invalidMeasurementsAreNotEvidence() {
        listOf(profile.copy(motionNoise = Float.NaN), profile.copy(rotationNoise = Float.POSITIVE_INFINITY),
            profile.copy(enterLux = -1f), profile.copy(exitLux = 3f)).forEach {
            assertEquals(SensitivityEvidence.CALIBRATION_UNAVAILABLE,
                SensitivityAdvice.evidence(GuardMode.POCKET, capability, it))
        }
    }

    @Test fun savedProfileIsOnlyAvailableEvidenceNotReliabilityCertification() {
        assertEquals(SensitivityEvidence.SAVED_PROFILE,
            SensitivityAdvice.evidence(GuardMode.POCKET, capability, profile))
    }
}
