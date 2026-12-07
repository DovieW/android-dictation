package dev.patrickgold.florisboard.mods.rotation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import dev.patrickgold.florisboard.R
import dev.patrickgold.florisboard.app.FlorisPreferenceStore
import dev.patrickgold.florisboard.app.settings.InstalledApp
import dev.patrickgold.florisboard.app.settings.dictate.isOverlayServiceEnabled
import dev.patrickgold.florisboard.app.settings.dictate.openAccessibilitySettings
import dev.patrickgold.florisboard.app.settings.loadInstalledApps
import dev.patrickgold.florisboard.lib.compose.FlorisScreen
import dev.patrickgold.florisboard.mods.system.SystemSettingsPermission
import dev.patrickgold.jetpref.datastore.model.collectAsState
import dev.patrickgold.jetpref.datastore.ui.Preference
import dev.patrickgold.jetpref.datastore.ui.SwitchPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.florisboard.lib.compose.FlorisCanvasIcon

@Composable
fun AppRotationScreen() = FlorisScreen {
    title = stringResource(R.string.mods__rotation)
    scrollable = false
    val prefs by FlorisPreferenceStore

    content {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val edits = remember { Mutex() }
        val stored by prefs.mods.rotationAppPackages.collectAsState()
        val selected = remember(stored) { stored.rotationPackageSet() }
        val initialSelection = remember { selected }
        val apps by produceState<List<InstalledApp>?>(null, context) {
            value = withContext(Dispatchers.IO) {
                loadInstalledApps(context, initialSelection)
                    .filter { it.pkg != context.packageName }
                    .sortedWith(compareBy({ it.pkg !in initialSelection }, { it.label.lowercase() }))
            }
        }
        var accessible by remember(context) { mutableStateOf(isOverlayServiceEnabled(context)) }
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { accessible = isOverlayServiceEnabled(context) }
        var search by rememberSaveable { mutableStateOf("") }
        val visibleApps = remember(apps, search) {
            val term = search.trim()
            apps?.filter { it.label.contains(term, ignoreCase = true) || it.pkg.contains(term, ignoreCase = true) }
        }

        LazyColumn {
            item(key = "controls", contentType = "controls") {
                SwitchPreference(
                    prefs.mods.appRotationEnabled,
                    title = stringResource(R.string.mods__rotation_enabled),
                    summary = stringResource(R.string.mods__rotation_behavior),
                    icon = Icons.Default.ScreenRotation,
                )
                SystemSettingsPermission()
                if (!accessible) {
                    Preference(
                        icon = Icons.Default.Accessibility,
                        title = stringResource(R.string.dictate__permissions_accessibility),
                        summary = stringResource(R.string.mods__rotation_accessibility),
                        onClick = { openAccessibilitySettings(context) },
                    )
                }
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text(stringResource(R.string.dictate__floating_button_apps_search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            when {
                visibleApps == null -> item(key = "loading", contentType = "status") {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                visibleApps.isEmpty() -> item(key = "empty", contentType = "status") {
                    Text(stringResource(R.string.mods__rotation_no_apps), Modifier.padding(16.dp))
                }
                else -> items(visibleApps, key = { it.pkg }, contentType = { "app" }) { app ->
                    val checked = app.pkg in selected
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                            .toggleable(value = checked, role = Role.Checkbox) { enabled ->
                                scope.launch {
                                    edits.withLock {
                                        val current = prefs.mods.rotationAppPackages.get().rotationPackageSet()
                                        val next = if (enabled) current + app.pkg else current - app.pkg
                                        prefs.mods.rotationAppPackages.set(next.sorted().joinToString(","))
                                    }
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                            app.icon?.let { FlorisCanvasIcon(drawable = it) }
                        }
                        Text(app.label, Modifier.weight(1f))
                        Checkbox(checked = checked, onCheckedChange = null)
                    }
                }
            }
        }
    }
}
