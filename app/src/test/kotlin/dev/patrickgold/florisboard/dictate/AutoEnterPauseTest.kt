package dev.patrickgold.florisboard.dictate

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AutoEnterPauseTest {
    private val pausedAt = 4_000_000L

    @Test
    fun `the default pause expires after five minutes`() {
        assertTrue(AutoEnterPause.isActive(pausedAt + 299_999, AutoEnterPause.DEFAULT_MINUTES, pausedAt, 0))
        assertFalse(AutoEnterPause.isActive(pausedAt + 300_000, AutoEnterPause.DEFAULT_MINUTES, pausedAt, 0))
    }

    @Test
    fun `changing the duration recalculates an existing pause`() {
        val now = pausedAt + 360_000
        assertFalse(AutoEnterPause.isActive(now, 5, pausedAt, 0))
        assertTrue(AutoEnterPause.isActive(now, 10, pausedAt, 0))
    }

    @Test
    fun `existing pauses use the new duration and cannot override a manual resume`() {
        val legacyUntil = pausedAt + 3_600_000
        assertTrue(AutoEnterPause.isActive(pausedAt + 299_999, 5, AutoEnterPause.UNSET, legacyUntil))
        assertFalse(AutoEnterPause.isActive(pausedAt + 300_000, 5, AutoEnterPause.UNSET, legacyUntil))
        assertFalse(AutoEnterPause.isActive(pausedAt + 1, 5, 0, legacyUntil))
    }
}
