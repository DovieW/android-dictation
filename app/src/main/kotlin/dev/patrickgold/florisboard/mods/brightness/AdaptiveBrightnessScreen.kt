package dev.patrickgold.florisboard.mods.brightness

import android.app.StatusBarManager
import android.content.ComponentName
import android.graphics.drawable.Icon
import android.os.Build
import android.provider.Settings
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import dev.patrickgold.florisboard.R
import dev.patrickgold.florisboard.lib.compose.FlorisScreen
import dev.patrickgold.florisboard.mods.system.ModSystemSettings
import dev.patrickgold.florisboard.mods.system.SystemSettingsPermission
import dev.patrickgold.jetpref.datastore.ui.Preference

@Composable
fun AdaptiveBrightnessScreen() = FlorisScreen {
    title = stringResource(R.string.mods__brightness)
    content {
        val context = LocalContext.current
        var adaptive by remember(context) {
            mutableStateOf(ModSystemSettings.readSwitch(context, Settings.System.SCREEN_BRIGHTNESS_MODE))
        }
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            adaptive = ModSystemSettings.readSwitch(context, Settings.System.SCREEN_BRIGHTNESS_MODE)
        }
        var tileAdded by remember { mutableStateOf(false) }
        val service = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(StatusBarManager::class.java)
        } else {
            null
        }

        Preference(
            icon = Icons.Default.BrightnessAuto,
            title = stringResource(R.string.mods__brightness_mode),
            summary = stringResource(
                if (adaptive) R.string.mods__brightness_adaptive else R.string.mods__brightness_manual,
            ),
        )
        SystemSettingsPermission()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && service != null) {
            val label = stringResource(R.string.mods__brightness)
            Preference(
                icon = Icons.Default.DashboardCustomize,
                title = stringResource(
                    if (tileAdded) R.string.mods__brightness_tile_added else R.string.mods__brightness_add_tile,
                ),
                summary = stringResource(R.string.mods__brightness_tile_help),
                onClick = {
                    service.requestAddTileService(
                        ComponentName(context, AdaptiveBrightnessTile::class.java),
                        label,
                        Icon.createWithResource(context, R.drawable.ic_mod_adaptive_brightness),
                        context.mainExecutor,
                    ) { result ->
                        tileAdded = result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ||
                            result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED
                    }
                },
            )
        } else {
            Text(stringResource(R.string.mods__brightness_tile_help))
        }
    }
}
