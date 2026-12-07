package dev.patrickgold.florisboard.app.settings.dictate

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.patrickgold.florisboard.R
import dev.patrickgold.florisboard.app.settings.search.settingsSearchAnchor
import dev.patrickgold.florisboard.dictate.overlay.ForegroundMediaAccess
import dev.patrickgold.florisboard.lib.compose.FlorisScreen
import dev.patrickgold.florisboard.mods.system.SystemSettingsPermission
import dev.patrickgold.jetpref.datastore.ui.Preference

@Composable
fun DictatePermissionsScreen() = FlorisScreen {
    title = stringResource(R.string.dictate__permissions_title)
    iconSpaceReserved = true

    content {
        val context = LocalContext.current
        val lifecycle = LocalLifecycleOwner.current.lifecycle
        var refreshCount by remember { mutableIntStateOf(0) }
        var showAccessibilityDisclosure by rememberSaveable { mutableStateOf(false) }
        DisposableEffect(lifecycle) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) refreshCount++
            }
            lifecycle.addObserver(observer)
            onDispose { lifecycle.removeObserver(observer) }
        }
        val requestPermission = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { refreshCount++ }

        val micGranted = remember(context, refreshCount) { context.hasPermission(Manifest.permission.RECORD_AUDIO) }
        val cameraGranted = remember(context, refreshCount) { context.hasPermission(Manifest.permission.CAMERA) }
        val notificationsEnabled = remember(context, refreshCount) {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
        val accessibilityEnabled = remember(context, refreshCount) { isOverlayServiceEnabled(context) }
        val mediaAllowed = remember(context, refreshCount) { ForegroundMediaAccess.isAllowed(context) }

        Preference(
            icon = Icons.Default.Mic,
            title = stringResource(R.string.dictate__permissions_microphone),
            summary = permissionSummary(micGranted, R.string.dictate__permissions_microphone_description),
            onClick = {
                if (micGranted) context.openAppDetails()
                else requestPermission.launch(Manifest.permission.RECORD_AUDIO)
            },
        )
        Preference(
            icon = Icons.Default.CameraAlt,
            title = stringResource(R.string.dictate__permissions_camera),
            summary = permissionSummary(cameraGranted, R.string.dictate__permissions_camera_description),
            onClick = {
                if (cameraGranted) context.openAppDetails()
                else requestPermission.launch(Manifest.permission.CAMERA)
            },
        )
        Preference(
            icon = Icons.Default.Notifications,
            title = stringResource(R.string.dictate__permissions_notifications),
            summary = permissionSummary(notificationsEnabled, R.string.dictate__permissions_notifications_description),
            onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !context.hasPermission(Manifest.permission.POST_NOTIFICATIONS)
                ) {
                    requestPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    if (!context.tryOpenSettings(intent)) context.openAppDetails()
                }
            },
        )
        Preference(
            icon = Icons.Default.Accessibility,
            title = stringResource(R.string.dictate__permissions_accessibility),
            summary = permissionSummary(accessibilityEnabled, R.string.dictate__permissions_accessibility_description),
            onClick = {
                if (accessibilityEnabled) openAccessibilitySettings(context)
                else showAccessibilityDisclosure = true
            },
        )
        Preference(
            icon = Icons.AutoMirrored.Filled.VolumeUp,
            modifier = Modifier.settingsSearchAnchor("dictate__permissions_media_title"),
            title = stringResource(R.string.dictate__permissions_media_title),
            summary = permissionSummary(mediaAllowed, R.string.dictate__permissions_media_description),
            onClick = {
                val openedDetails = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                        .putExtra(
                            Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                            ForegroundMediaAccess.component(context).flattenToString(),
                        )
                    context.tryOpenSettings(intent)
                } else {
                    false
                }
                if (!openedDetails && !context.tryOpenSettings(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))) {
                    Toast.makeText(context, R.string.dictate__permissions_settings_unavailable, Toast.LENGTH_SHORT).show()
                }
            },
        )
        SystemSettingsPermission()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ScreenshotFolderPreference()
        }
        Preference(
            icon = Icons.Default.Settings,
            title = stringResource(R.string.dictate__permissions_app_info),
            summary = stringResource(R.string.dictate__permissions_app_info_description),
            onClick = { context.openAppDetails() },
        )

        if (showAccessibilityDisclosure) {
            AlertDialog(
                onDismissRequest = { showAccessibilityDisclosure = false },
                title = { Text(stringResource(R.string.dictate__permissions_accessibility)) },
                text = {
                    Text(
                        stringResource(
                            R.string.dictate__permissions_accessibility_disclosure,
                            stringResource(R.string.floris_app_name),
                        ),
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        showAccessibilityDisclosure = false
                        openAccessibilitySettings(context)
                    }) {
                        Text(stringResource(R.string.dictation_shortcut_accessibility_button))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAccessibilityDisclosure = false }) {
                        Text(stringResource(android.R.string.cancel))
                    }
                },
            )
        }
    }
}

@Composable
private fun permissionSummary(allowed: Boolean, @StringRes description: Int): String = stringResource(
    R.string.dictate__permissions_status,
    stringResource(if (allowed) R.string.dictate__permissions_allowed else R.string.dictate__permissions_not_allowed),
    stringResource(description),
)

private fun Context.hasPermission(permission: String): Boolean =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

private fun Context.openAppDetails() {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
    if (!tryOpenSettings(intent)) {
        Toast.makeText(this, R.string.dictate__permissions_settings_unavailable, Toast.LENGTH_SHORT).show()
    }
}

private fun Context.tryOpenSettings(intent: Intent): Boolean = try {
    startActivity(intent)
    true
} catch (_: ActivityNotFoundException) {
    false
}
