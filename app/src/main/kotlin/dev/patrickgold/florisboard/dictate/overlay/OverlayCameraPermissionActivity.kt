package dev.patrickgold.florisboard.dictate.overlay

import android.Manifest
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import dev.patrickgold.florisboard.R

/** Hosts the Android permission prompt. Picture capture runs in the accessibility service. */
class OverlayCameraPermissionActivity : ComponentActivity() {
    private val requestCamera = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val message = if (granted) R.string.dictation_camera_ready else R.string.dictation_camera_permission
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) requestCamera.launch(Manifest.permission.CAMERA)
    }
}
