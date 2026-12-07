package dev.patrickgold.florisboard.dictate

internal object AutoEnterPause {
    const val DEFAULT_MINUTES = 5
    const val MIN_MINUTES = 1
    const val MAX_MINUTES = 60
    const val UNSET = -1L
    private const val MINUTE_MS = 60_000L
    private const val LEGACY_PAUSE_MS = 60 * MINUTE_MS

    fun isActive(now: Long, minutes: Int, pausedAt: Long, legacyPausedUntil: Long): Boolean {
        val start = if (pausedAt == UNSET) legacyPausedUntil - LEGACY_PAUSE_MS else pausedAt
        return start > 0 && now < start + minutes.coerceIn(MIN_MINUTES, MAX_MINUTES) * MINUTE_MS
    }
}
