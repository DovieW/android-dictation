package dev.patrickgold.florisboard.dictate.overlay

import android.app.Activity
import android.app.KeyguardManager
import android.media.AudioManager
import android.os.Bundle
import android.view.WindowManager

/** Applies a tap from a visible window on Android 17, which restricts background volume changes. */
class VolumeDownTapActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
        )
    }

    override fun onResume() {
        super.onResume()
        window.decorView.post {
            if (isFinishing || isDestroyed) return@post
            if (!getSystemService(KeyguardManager::class.java).isKeyguardLocked) {
                lowerVolume(getSystemService(AudioManager::class.java))
            }
            finish()
        }
    }
}

internal fun lowerVolume(audio: AudioManager) {
    try {
        audio.adjustVolume(AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
    } catch (_: SecurityException) {
        // Android can disallow changing the ringer stream while Do Not Disturb is active.
    }
}
