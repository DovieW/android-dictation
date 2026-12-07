package dev.patrickgold.florisboard.mods.system

import android.content.ActivityNotFoundException
import android.provider.Settings
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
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
import dev.patrickgold.florisboard.app.FlorisPreferenceModel
import dev.patrickgold.jetpref.datastore.ui.Preference
import dev.patrickgold.jetpref.datastore.ui.PreferenceUiScope

@Composable
internal fun PreferenceUiScope<FlorisPreferenceModel>.SystemSettingsPermission() {
    val context = LocalContext.current
    var granted by remember(context) { mutableStateOf(Settings.System.canWrite(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { granted = Settings.System.canWrite(context) }

    Preference(
        icon = Icons.Default.Settings,
        title = stringResource(R.string.mods__system_settings_title),
        summary = stringResource(
            if (granted) R.string.mods__system_settings_allowed else R.string.mods__system_settings_denied,
        ),
        onClick = {
            try {
                context.startActivity(ModSystemSettings.permissionIntent(context))
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(context, R.string.dictate__permissions_settings_unavailable, Toast.LENGTH_SHORT).show()
            }
        },
    )
}
