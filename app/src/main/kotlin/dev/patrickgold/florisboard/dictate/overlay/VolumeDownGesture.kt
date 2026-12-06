package dev.patrickgold.florisboard.dictate.overlay

/** Pairs each consumed key down with its release and runs at most one action per press. */
internal class VolumeDownGesture {
    enum class Down { STARTED, REPEAT, PASSTHROUGH }
    enum class Up { TAP, CONSUMED, PASSTHROUGH }

    private data class Press(val downTime: Long, var holdPending: Boolean = true)

    private val presses = mutableMapOf<Int, Press>()
    private val chordKeys = mutableSetOf<Pair<Int, Int>>()

    fun keyDown(deviceId: Int, downTime: Long, repeat: Boolean, enabled: Boolean): Down {
        if (presses[deviceId]?.downTime == downTime) return Down.REPEAT
        if (repeat) return Down.PASSTHROUGH
        presses.remove(deviceId)
        if (!enabled || chordKeys.isNotEmpty()) return Down.PASSTHROUGH

        presses[deviceId] = Press(downTime)
        return Down.STARTED
    }

    /** Called by the timer. A release, a chord, or an earlier timer can already have handled it. */
    fun takeHold(deviceId: Int, downTime: Long): Boolean {
        val press = presses[deviceId]?.takeIf { it.downTime == downTime && it.holdPending } ?: return false
        press.holdPending = false
        return true
    }

    fun keyUp(deviceId: Int, downTime: Long, cancelled: Boolean): Up {
        val press = presses[deviceId]?.takeIf { it.downTime == downTime } ?: return Up.PASSTHROUGH
        presses.remove(deviceId)
        return if (press.holdPending && !cancelled) Up.TAP else Up.CONSUMED
    }

    fun chordKey(deviceId: Int, keyCode: Int, down: Boolean) {
        val key = deviceId to keyCode
        if (down) {
            chordKeys.add(key)
            presses.values.forEach { it.holdPending = false }
        } else {
            chordKeys.remove(key)
        }
    }

    fun clear() {
        presses.clear()
        chordKeys.clear()
    }

    companion object {
        const val HOLD_MS = 550L
    }
}
