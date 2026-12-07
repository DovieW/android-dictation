package dev.patrickgold.florisboard.dictate.overlay

import android.Manifest
import android.app.AlertDialog
import android.app.KeyguardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import dev.patrickgold.florisboard.FlorisApplication
import dev.patrickgold.florisboard.R
import dev.patrickgold.florisboard.app.FlorisAppActivity
import dev.patrickgold.florisboard.app.FlorisPreferenceStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Opens the dictation overlay while keeping the current editor focused. */
class DictationShortcutActivity : ComponentActivity() {
    private val prefs by FlorisPreferenceStore
    private val requestMicrophone = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The shortcut needs a visible activity to start the microphone foreground service.
        // Keep this window out of the input path so the editor beneath it can keep its focus.
        window.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        lifecycleScope.launch {
            (application as FlorisApplication).preferenceStoreLoaded.first { it }
            lifecycle.currentStateFlow.first { it.isAtLeast(Lifecycle.State.RESUMED) }
            handleShortcut()
        }
    }

    private fun handleShortcut() {
        if (getSystemService(KeyguardManager::class.java).isKeyguardLocked) {
            finish()
            return
        }
        registerSettingsShortcut()
        val launcher = intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_LAUNCHER)
        val hardware = intent.getBooleanExtra(EXTRA_HARDWARE_SHORTCUT, false)
        when {
            !hardware && (!prefs.internal.isImeSetUp.get() || (launcher && !prefs.mods.dictationFromLauncher.get())) -> {
                startActivity(
                    Intent(this, FlorisAppActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
                finish()
            }
            !DictateAccessibilityService.connected.value -> showAccessibilityPrompt()
            checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED -> {
                window.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
                requestMicrophone.launch(Manifest.permission.RECORD_AUDIO)
            }
            else -> {
                DictateAccessibilityService.invokeShortcut()
                finish()
            }
        }
    }

    private fun showAccessibilityPrompt() {
        window.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        AlertDialog.Builder(this)
            .setTitle(R.string.dictation_shortcut_accessibility_title)
            .setMessage(getString(R.string.dictation_shortcut_accessibility_description, getString(R.string.floris_app_name)))
            .setPositiveButton(R.string.dictation_shortcut_accessibility_button) { _, _ ->
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
            .setNegativeButton(android.R.string.cancel, null)
            .setOnDismissListener { finish() }
            .show()
    }

    private fun registerSettingsShortcut() {
        val shortcuts = getSystemService(ShortcutManager::class.java)
        val existing = shortcuts.dynamicShortcuts.firstOrNull { it.id == "dictation-settings" }
        if (existing?.intent?.dataString == DICTATION_SETTINGS_URI) return
        val settings = ShortcutInfo.Builder(this, "dictation-settings")
            .setShortLabel(getString(R.string.dictation_shortcut_settings))
            .setIntent(
                Intent(Intent.ACTION_VIEW, Uri.parse(DICTATION_SETTINGS_URI), this, FlorisAppActivity::class.java)
                    .addCategory(Intent.CATEGORY_BROWSABLE),
            )
            .build()
        if (existing == null) {
            shortcuts.addDynamicShortcuts(listOf(settings))
        } else {
            shortcuts.updateShortcuts(listOf(settings))
        }
    }

    companion object {
        internal const val EXTRA_HARDWARE_SHORTCUT = "hardwareShortcut"
        private const val DICTATION_SETTINGS_URI = "ui://florisboard/settings/dictate"
    }
}
