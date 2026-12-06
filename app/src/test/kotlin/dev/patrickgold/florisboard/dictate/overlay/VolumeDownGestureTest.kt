package dev.patrickgold.florisboard.dictate.overlay

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VolumeDownGestureTest {
    private val gesture = VolumeDownGesture()

    @Test
    fun `a tap lowers the volume once`() {
        assertTrue(gesture.keyDown(1, 1000, 2300, repeat = false, enabled = true))
        assertEquals(VolumeDownGesture.Release.TAP, gesture.keyUp(1, 1000, 2849, cancelled = false))
        assertNull(gesture.keyUp(1, 1000, 2849, cancelled = false))
    }

    @Test
    fun `a held key including repeats triggers once when released`() {
        assertTrue(gesture.keyDown(1, 1000, 1000, repeat = false, enabled = true))
        assertTrue(gesture.keyDown(1, 1000, 1000, repeat = true, enabled = true))
        assertEquals(VolumeDownGesture.Release.HOLD, gesture.keyUp(1, 1000, 1550, cancelled = false))
        assertNull(gesture.keyUp(1, 1000, 1800, cancelled = false))
    }

    @Test
    fun `an unclaimed down and its release pass through`() {
        assertFalse(gesture.keyDown(1, 1000, 1000, repeat = false, enabled = false))
        assertFalse(gesture.keyDown(1, 1000, 1000, repeat = true, enabled = true))
        assertNull(gesture.keyUp(1, 1000, 2000, cancelled = false))
    }

    @Test
    fun `a system cancellation never adjusts volume or starts dictation`() {
        assertTrue(gesture.keyDown(1, 1000, 1000, repeat = false, enabled = true))
        assertEquals(VolumeDownGesture.Release.CANCELLED, gesture.keyUp(1, 1000, 1600, cancelled = true))
    }

    @Test
    fun `a chord cancels a pending hold and leaves later single presses available`() {
        assertTrue(gesture.keyDown(1, 1000, 1000, repeat = false, enabled = true))
        gesture.chordKey(2, 26, down = true)
        assertEquals(VolumeDownGesture.Release.CANCELLED, gesture.keyUp(1, 1000, 1800, cancelled = false))
        assertFalse(gesture.keyDown(1, 2000, 2000, repeat = false, enabled = true))
        gesture.chordKey(2, 26, down = false)
        assertTrue(gesture.keyDown(1, 3000, 3000, repeat = false, enabled = true))
        assertEquals(VolumeDownGesture.Release.HOLD, gesture.keyUp(1, 3000, 3600, cancelled = false))
    }

    @Test
    fun `a new down replaces a stale press when Android handled the earlier release`() {
        assertTrue(gesture.keyDown(1, 1000, 1000, repeat = false, enabled = true))
        assertTrue(gesture.keyDown(1, 2000, 2000, repeat = false, enabled = true))
        assertNull(gesture.keyUp(1, 1000, 2100, cancelled = false))
        assertEquals(VolumeDownGesture.Release.TAP, gesture.keyUp(1, 2000, 2100, cancelled = false))
    }
}
