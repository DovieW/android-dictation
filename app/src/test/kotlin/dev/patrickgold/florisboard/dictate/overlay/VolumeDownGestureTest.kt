package dev.patrickgold.florisboard.dictate.overlay

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VolumeDownGestureTest {
    private val gesture = VolumeDownGesture()

    @Test
    fun `a tap lowers the volume once`() {
        assertEquals(VolumeDownGesture.Down.STARTED, gesture.keyDown(1, 1000, repeat = false, enabled = true))
        assertEquals(VolumeDownGesture.Up.TAP, gesture.keyUp(1, 1000, cancelled = false))
        assertFalse(gesture.takeHold(1, 1000))
        assertEquals(VolumeDownGesture.Up.PASSTHROUGH, gesture.keyUp(1, 1000, cancelled = false))
    }

    @Test
    fun `each hold triggers once while down and release does nothing`() {
        for (downTime in listOf(1000L, 2000L)) {
            assertEquals(VolumeDownGesture.Down.STARTED, gesture.keyDown(1, downTime, repeat = false, enabled = true))
            assertEquals(VolumeDownGesture.Down.REPEAT, gesture.keyDown(1, downTime, repeat = true, enabled = true))
            assertTrue(gesture.takeHold(1, downTime))
            assertEquals(VolumeDownGesture.Down.REPEAT, gesture.keyDown(1, downTime, repeat = true, enabled = true))
            assertFalse(gesture.takeHold(1, downTime))
            assertEquals(VolumeDownGesture.Up.CONSUMED, gesture.keyUp(1, downTime, cancelled = false))
        }
    }

    @Test
    fun `an unclaimed down and its release pass through`() {
        assertEquals(VolumeDownGesture.Down.PASSTHROUGH, gesture.keyDown(1, 1000, repeat = false, enabled = false))
        assertEquals(VolumeDownGesture.Down.PASSTHROUGH, gesture.keyDown(1, 1000, repeat = true, enabled = true))
        assertFalse(gesture.takeHold(1, 1000))
        assertEquals(VolumeDownGesture.Up.PASSTHROUGH, gesture.keyUp(1, 1000, cancelled = false))
    }

    @Test
    fun `a system cancellation never adjusts volume or starts dictation`() {
        assertEquals(VolumeDownGesture.Down.STARTED, gesture.keyDown(1, 1000, repeat = false, enabled = true))
        assertEquals(VolumeDownGesture.Up.CONSUMED, gesture.keyUp(1, 1000, cancelled = true))
        assertFalse(gesture.takeHold(1, 1000))
    }

    @Test
    fun `a chord cancels a pending hold and leaves later single presses available`() {
        assertEquals(VolumeDownGesture.Down.STARTED, gesture.keyDown(1, 1000, repeat = false, enabled = true))
        gesture.chordKey(2, 26, down = true)
        assertFalse(gesture.takeHold(1, 1000))
        assertEquals(VolumeDownGesture.Up.CONSUMED, gesture.keyUp(1, 1000, cancelled = false))
        assertEquals(VolumeDownGesture.Down.PASSTHROUGH, gesture.keyDown(1, 2000, repeat = false, enabled = true))
        gesture.chordKey(2, 26, down = false)
        assertEquals(VolumeDownGesture.Down.STARTED, gesture.keyDown(1, 3000, repeat = false, enabled = true))
        assertTrue(gesture.takeHold(1, 3000))
    }

    @Test
    fun `a new down replaces a stale press when Android handled the earlier release`() {
        assertEquals(VolumeDownGesture.Down.STARTED, gesture.keyDown(1, 1000, repeat = false, enabled = true))
        assertEquals(VolumeDownGesture.Down.STARTED, gesture.keyDown(1, 2000, repeat = false, enabled = true))
        assertFalse(gesture.takeHold(1, 1000))
        assertEquals(VolumeDownGesture.Up.PASSTHROUGH, gesture.keyUp(1, 1000, cancelled = false))
        assertEquals(VolumeDownGesture.Up.TAP, gesture.keyUp(1, 2000, cancelled = false))
    }

    @Test
    fun `clearing the shortcut invalidates a pending hold`() {
        assertEquals(VolumeDownGesture.Down.STARTED, gesture.keyDown(1, 1000, repeat = false, enabled = true))
        gesture.clear()
        assertFalse(gesture.takeHold(1, 1000))
    }
}
