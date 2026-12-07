package dev.patrickgold.florisboard.app.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.patrickgold.florisboard.R
import dev.patrickgold.florisboard.app.LocalNavController
import dev.patrickgold.florisboard.app.Routes
import dev.patrickgold.florisboard.lib.compose.FlorisScreen
import dev.patrickgold.jetpref.datastore.ui.Preference
import dev.patrickgold.jetpref.datastore.ui.PreferenceGroup

@Composable
fun ModsHomeScreen() = FlorisScreen {
    title = stringResource(R.string.floris_app_name)
    navigationIconVisible = false
    val navController = LocalNavController.current

    actions {
        IconButton(onClick = { navController.navigate(Routes.Settings.Search) }) {
            Icon(Icons.Default.Search, contentDescription = stringResource(R.string.settings__search__title))
        }
    }

    content {
        SettingsRecoveryNotice()

        Preference(
            icon = Icons.Default.Mic,
            title = stringResource(R.string.mods__dictation),
            summary = stringResource(R.string.mods__dictation_summary),
            onClick = { navController.navigate(Routes.Settings.Dictate) },
        )
        Preference(
            icon = Icons.Default.Security,
            title = stringResource(R.string.dictate__permissions_title),
            summary = stringResource(R.string.dictate__permissions_summary),
            onClick = { navController.navigate(Routes.Settings.DictatePermissions) },
        )
        Preference(
            icon = Icons.Default.Settings,
            title = stringResource(R.string.mods__all_settings),
            onClick = { navController.navigate(Routes.Settings.Home) },
        )
        PreferenceGroup(title = stringResource(R.string.backup_and_restore__title)) {
            Preference(
                icon = Icons.Default.Backup,
                title = stringResource(R.string.backup_and_restore__back_up__title),
                onClick = { navController.navigate(Routes.Settings.Backup) },
            )
            Preference(
                icon = Icons.Default.Restore,
                title = stringResource(R.string.backup_and_restore__restore__title),
                onClick = { navController.navigate(Routes.Settings.Restore) },
            )
        }
    }
}
