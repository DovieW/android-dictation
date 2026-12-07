package dev.patrickgold.florisboard.mods.rotation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppRotationSessionTest {
    @Test
    fun `restores rotation lock on leaving the selected apps`() {
        val settings = TestSettings()
        val session = AppRotationSession(settings)

        session.reconcile(true)
        session.reconcile(true)
        assertTrue(settings.autoRotateEnabled)
        assertTrue(settings.ownsChange)
        assertEquals(listOf(true), settings.writes)

        session.reconcile(false)
        session.reconcile(false)
        assertFalse(settings.autoRotateEnabled)
        assertFalse(settings.ownsChange)
        assertEquals(listOf(true, false), settings.writes)
    }

    @Test
    fun `keeps auto rotate on when it was already enabled`() {
        val settings = TestSettings(autoRotateEnabled = true)
        val session = AppRotationSession(settings)

        session.reconcile(true)
        session.reconcile(false)

        assertTrue(settings.autoRotateEnabled)
        assertFalse(settings.ownsChange)
        assertTrue(settings.writes.isEmpty())
    }

    @Test
    fun `yields to rotation changes the user makes during a visit`() {
        val settings = TestSettings()
        val session = AppRotationSession(settings)
        session.reconcile(true)

        settings.autoRotateEnabled = false
        session.reconcile(true)
        assertFalse(settings.ownsChange)
        assertFalse(settings.autoRotateEnabled)

        settings.autoRotateEnabled = true
        session.reconcile(false)
        assertTrue(settings.autoRotateEnabled)
        assertEquals(listOf(true), settings.writes)
    }

    @Test
    fun `restores a change owned by the previous process`() {
        val settings = TestSettings(autoRotateEnabled = true, ownsChange = true)

        AppRotationSession(settings).reconcile(false)

        assertFalse(settings.autoRotateEnabled)
        assertFalse(settings.ownsChange)
        assertEquals(listOf(false), settings.writes)
    }

    @Test
    fun `retains restoration state through a revoked permission`() {
        val settings = TestSettings(autoRotateEnabled = true, ownsChange = true, canWrite = false)
        val session = AppRotationSession(settings)

        session.reconcile(false)
        assertTrue(settings.ownsChange)

        settings.canWrite = true
        session.reconcile(false)
        assertFalse(settings.autoRotateEnabled)
        assertFalse(settings.ownsChange)
        assertEquals(listOf(false), settings.writes)
    }

    @Test
    fun `does not change rotation if the recovery marker cannot be saved`() {
        val settings = TestSettings(allowSave = false)

        AppRotationSession(settings).reconcile(true)

        assertFalse(settings.autoRotateEnabled)
        assertFalse(settings.ownsChange)
        assertTrue(settings.writes.isEmpty())
    }

    private class TestSettings(
        override var autoRotateEnabled: Boolean = false,
        override var ownsChange: Boolean = false,
        override var canWrite: Boolean = true,
        val allowSave: Boolean = true,
    ) : RotationSettings {
        val writes = mutableListOf<Boolean>()

        override fun setAutoRotate(enabled: Boolean): Boolean {
            if (!canWrite) return false
            writes += enabled
            autoRotateEnabled = enabled
            return true
        }

        override fun saveOwnership(owned: Boolean): Boolean {
            if (!allowSave) return false
            ownsChange = owned
            return true
        }
    }
}
