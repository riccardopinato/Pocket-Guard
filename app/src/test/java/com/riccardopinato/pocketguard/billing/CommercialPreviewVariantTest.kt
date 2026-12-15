package com.riccardopinato.pocketguard.billing

import com.riccardopinato.pocketguard.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Debug variant entitlement contract. Release is statically guarded in CI
 * because this project's current Gradle setup does not expose testReleaseUnitTest.
 */
class CommercialPreviewVariantTest {
    @Test
    fun proPreviewIsNeverEnabledForReleaseVariant() {
        val expected = System.getProperty("pockara.expectedPreview", "false").toBoolean()
        assertEquals(
            "PRELAUNCH_PRO_PREVIEW must be debug-only, not a shipping entitlement",
            expected,
            BuildConfig.PRELAUNCH_PRO_PREVIEW
        )
        if (BuildConfig.PRELAUNCH_PRO_PREVIEW) {
            assertEquals("debug", BuildConfig.BUILD_TYPE)
        }
    }
}
