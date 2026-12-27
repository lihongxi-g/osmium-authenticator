package com.safekey.authenticator.data

import org.junit.Assert.assertEquals
import org.junit.Test

class TopBarBlurRadiusTest {
    @Test
    fun missingRadiusKeepsThePrevious28DpEffect() {
        assertEquals(28, AppSettings().topBarBlurRadiusDp)
        assertEquals(28, AppSettings.clampTopBarBlurRadiusDp(null))
    }

    @Test
    fun savedRadiusIsRestoredWithinTheSupportedRange() {
        assertEquals(36, AppSettings.clampTopBarBlurRadiusDp(36))
        assertEquals(8, AppSettings.clampTopBarBlurRadiusDp(Int.MIN_VALUE))
        assertEquals(48, AppSettings.clampTopBarBlurRadiusDp(Int.MAX_VALUE))
    }
}
