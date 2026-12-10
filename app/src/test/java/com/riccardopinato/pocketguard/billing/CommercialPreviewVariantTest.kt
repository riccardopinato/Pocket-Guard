package com.riccardopinato.pocketguard.billing

import com.riccardopinato.pocketguard.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Variant-specific entitlement contract. Both debug and release unit-test tasks
 * must execute this test; a debug-only run would not protect the shipping AAB.
 */
class CommercialPreviewVariantTest {
    @Test
    fun proPreviewIsNeverEnabledForReleaseVariant() {
        val expected = BuildConfig.BUILD_TYPE == "debug"
        assertEquals(
            "PRELAUNCH_PRO_PREVIEW must be debug-only, not a shipping entitlement",
            expected,
            BuildConfig.PRELAUNCH_PRO_PREVIEW
        )
    }
}
