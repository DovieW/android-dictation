package dev.patrickgold.florisboard.dictate.overlay

import dev.patrickgold.florisboard.dictate.VolumeDownAction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VolumeDownGestureTest {
    private val gesture = VolumeDownGesture()
    private val hold = VolumeDownGesture.Target("test.app", VolumeDownAction.HOLD)

    @Test
    fun `a tap lowers the volume once`() {
        assertEquals(VolumeDownGesture.Down.STARTED, gesture.keyDown(1, 1000, repeat = false, target = hold))
        assertEquals(VolumeDownGesture.Up.TAP, gesture.keyUp(1, 1000, cancelled = false))
        assertFalse(gesture.takeHold(1, 1000))
        assertEquals(VolumeDownGesture.Up.PASSTHROUGH, gesture.keyUp(1, 1000, cancelled = false))
    }

    @Test
    fun `each hold triggers once while down and release does nothing`() {
        for (downTime in listOf(1000L, 2000L)) {
            assertEquals(VolumeDownGesture.Down.STARTED, gesture.keyDown(1, downTime, repeat = false, target = hold))
            assertEquals(VolumeDownGesture.Down.REPEAT, gesture.keyDown(1, downTime, repeat = true, target = hold))
            assertTrue(gesture.takeHold(1, downTime))
            assertEquals(VolumeDownGesture.Down.REPEAT, gesture.keyDown(1, downTime, repeat = true, target = hold))
            assertFalse(gesture.takeHold(1, downTime))
            assertEquals(VolumeDownGesture.Up.CONSUMED, gesture.keyUp(1, downTime, cancelled = false))
        }
    }

    @Test
    fun `an unclaimed down and its release pass through`() {
        assertEquals(VolumeDownGesture.Down.PASSTHROUGH, gesture.keyDown(1, 1000, repeat = false, target = null))
        assertEquals(VolumeDownGesture.Down.PASSTHROUGH, gesture.keyDown(1, 1000, repeat = true, target = hold))
        assertFalse(gesture.takeHold(1, 1000))
        assertEquals(VolumeDownGesture.Up.PASSTHROUGH, gesture.keyUp(1, 1000, cancelled = false))
    }

    @Test
    fun `a system cancellation never adjusts volume or starts dictation`() {
        assertEquals(VolumeDownGesture.Down.STARTED, gesture.keyDown(1, 1000, repeat = false, target = hold))
        assertEquals(VolumeDownGesture.Up.CONSUMED, gesture.keyUp(1, 1000, cancelled = true))
        assertFalse(gesture.takeHold(1, 1000))
    }

    @Test
    fun `a chord cancels a pending hold and leaves later single presses available`() {
        assertEquals(VolumeDownGesture.Down.STARTED, gesture.keyDown(1, 1000, repeat = false, target = hold))
        gesture.chordKey(2, 26, down = true)
        assertFalse(gesture.takeHold(1, 1000))
        assertEquals(VolumeDownGesture.Up.CONSUMED, gesture.keyUp(1, 1000, cancelled = false))
        assertEquals(VolumeDownGesture.Down.PASSTHROUGH, gesture.keyDown(1, 2000, repeat = false, target = hold))
        gesture.chordKey(2, 26, down = false)
        assertEquals(VolumeDownGesture.Down.STARTED, gesture.keyDown(1, 3000, repeat = false, target = hold))
        assertTrue(gesture.takeHold(1, 3000))
    }

    @Test
    fun `a new down replaces a stale press when Android handled the earlier release`() {
        assertEquals(VolumeDownGesture.Down.STARTED, gesture.keyDown(1, 1000, repeat = false, target = hold))
        assertEquals(VolumeDownGesture.Down.STARTED, gesture.keyDown(1, 2000, repeat = false, target = hold))
        assertFalse(gesture.takeHold(1, 1000))
        assertEquals(VolumeDownGesture.Up.PASSTHROUGH, gesture.keyUp(1, 1000, cancelled = false))
        assertEquals(VolumeDownGesture.Up.TAP, gesture.keyUp(1, 2000, cancelled = false))
    }

    @Test
    fun `clearing the shortcut invalidates a pending hold`() {
        assertEquals(VolumeDownGesture.Down.STARTED, gesture.keyDown(1, 1000, repeat = false, target = hold))
        gesture.clear()
        assertFalse(gesture.takeHold(1, 1000))
    }

    @Test
    fun `the release can check the app and action that claimed the press`() {
        val tap = VolumeDownGesture.Target("test.tap", VolumeDownAction.TAP)
        assertEquals(VolumeDownGesture.Down.STARTED, gesture.keyDown(1, 1000, repeat = false, target = tap))
        assertEquals(VolumeDownGesture.Down.REPEAT, gesture.keyDown(1, 1000, repeat = true, target = hold))
        assertEquals(tap, gesture.targetFor(1, 1000))
        assertEquals(VolumeDownGesture.Up.TAP, gesture.keyUp(1, 1000, cancelled = false))
        assertEquals(null, gesture.targetFor(1, 1000))
    }
}
