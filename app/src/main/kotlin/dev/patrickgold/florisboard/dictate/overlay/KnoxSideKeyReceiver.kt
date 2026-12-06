package dev.patrickgold.florisboard.dictate.overlay

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Receives a side-key press configured by Knox Service Plugin. */
class KnoxSideKeyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != "com.doview.dictation.action.KNOX_SIDE_KEY_PRESS") return

        context.startActivity(
            Intent(context, DictationShortcutActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
