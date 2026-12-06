package dev.patrickgold.florisboard.dictate.overlay

/** Pairs each consumed key down with its release and runs at most one action per press. */
internal class VolumeDownGesture {
    enum class Release { TAP, HOLD, CANCELLED }

    private data class Press(val downTime: Long, val handledAt: Long, var cancelled: Boolean = false)

    private val presses = mutableMapOf<Int, Press>()
    private val chordKeys = mutableSetOf<Pair<Int, Int>>()

    fun keyDown(deviceId: Int, downTime: Long, handledAt: Long, repeat: Boolean, enabled: Boolean): Boolean {
        if (presses[deviceId]?.downTime == downTime) return true
        if (repeat) return false
        presses.remove(deviceId)
        if (!enabled || chordKeys.isNotEmpty()) return false

        presses[deviceId] = Press(downTime, handledAt)
        return true
    }

    fun keyUp(deviceId: Int, downTime: Long, handledAt: Long, cancelled: Boolean): Release? {
        val press = presses[deviceId]?.takeIf { it.downTime == downTime } ?: return null
        presses.remove(deviceId)
        return when {
            cancelled || press.cancelled -> Release.CANCELLED
            handledAt - press.handledAt >= HOLD_MS -> Release.HOLD
            else -> Release.TAP
        }
    }

    fun chordKey(deviceId: Int, keyCode: Int, down: Boolean) {
        val key = deviceId to keyCode
        if (down) {
            chordKeys.add(key)
            presses.values.forEach { it.cancelled = true }
        } else {
            chordKeys.remove(key)
        }
    }

    fun clear() {
        presses.clear()
        chordKeys.clear()
    }

    private companion object {
        const val HOLD_MS = 550L
    }
}
