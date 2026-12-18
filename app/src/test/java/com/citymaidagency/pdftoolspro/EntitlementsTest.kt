package com.citymaidagency.pdftoolspro

import org.junit.Assert.*
import org.junit.Test

class EntitlementsTest {
    @Test fun subscriptionCacheExpiresAndRejectsClockRollback() {
        val verified = 1_000_000L
        assertTrue(Entitlements.subscriptionCached(true, verified, verified + 1000))
        assertFalse(Entitlements.subscriptionCached(false, verified, verified))
        assertFalse(Entitlements.subscriptionCached(true, verified, verified - 1))
        assertFalse(Entitlements.subscriptionCached(true, verified, verified + 73L * 3600 * 1000))
        assertFalse(Entitlements.subscriptionCached(true, 0, verified))
    }
}
