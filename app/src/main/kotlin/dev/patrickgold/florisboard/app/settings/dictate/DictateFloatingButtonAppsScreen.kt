/*
 * Copyright (C) 2026 DevEmperor (Dictate)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 */

package dev.patrickgold.florisboard.app.settings.dictate

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import dev.patrickgold.florisboard.R
import dev.patrickgold.florisboard.app.FlorisPreferenceStore
import dev.patrickgold.florisboard.dictate.DictateFloatingButtonAppScope
import dev.patrickgold.florisboard.dictate.DictationAppRules
import dev.patrickgold.florisboard.dictate.VolumeDownAction
import dev.patrickgold.florisboard.dictate.VolumeDownAppRules
import dev.patrickgold.florisboard.dictate.overlay.BubbleApps
import dev.patrickgold.florisboard.lib.compose.FlorisScreen
import dev.patrickgold.jetpref.datastore.model.collectAsState
import dev.patrickgold.jetpref.datastore.model.PreferenceData
import dev.patrickgold.jetpref.datastore.ui.SwitchPreference
import dev.patrickgold.jetpref.material.ui.JetPrefListItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.florisboard.lib.compose.FlorisCanvasIcon
import org.florisboard.lib.compose.florisScrollbar
import org.florisboard.lib.compose.rippleClickable
import org.florisboard.lib.compose.stringRes

/**
 * Where the floating dictation button may appear (issue #392).
 *
 * The mode decides how the list below it is read, and the list is only shown once there is a mode that
 * reads it — a greyed-out list of a hundred apps would be a worse lie than no list at all (#297).
 */
@Composable
fun DictateFloatingButtonAppsScreen() = FlorisScreen {
    title = stringRes(R.string.dictate__floating_button_apps_title)
    scrollable = false

    val prefs by FlorisPreferenceStore

    content {
        val context = LocalContext.current
        val coroutineScope = rememberCoroutineScope()
        val scope by prefs.dictate.floatingButtonAppScope.collectAsState()
        val apps by prefs.dictate.floatingButtonApps.collectAsState()
        val anchors by prefs.dictate.floatingButtonPositions.collectAsState()
        val selected = apps.toSet()

        var searchTerm by remember { mutableStateOf(TextFieldValue()) }

        // Apps the button has actually been used in, from the remembered positions (#323). They are here
        // because package visibility is limited to launchable apps: without this, an app with no launcher
        // entry could never be ticked, and in "only the apps below" that means never reachable at all.
        val known = remember(anchors) { anchors.entries.map { it.pkg }.toSet() + selected }
        val installed by produceState<List<InstalledApp>?>(initialValue = null, known) {
            value = withContext(Dispatchers.IO) { loadInstalledApps(context, known) }
        }

        // Sorted once, against the selection the screen opened with: ticking a box must not make the row
        // jump out from under the finger, but opening the screen should still put your own choices on top.
        val initiallySelected = remember { selected }
        val ordered = remember(installed) {
            installed?.sortedWith(
                compareBy({ it.pkg !in initiallySelected }, { it.label.lowercase() }),
            )
        }
        val filtered = remember(ordered, searchTerm.text) {
            val term = searchTerm.text.trim().lowercase()
            when {
                ordered == null -> null
                term.isEmpty() -> ordered
                else -> ordered.filter {
                    it.label.lowercase().contains(term) || it.pkg.lowercase().contains(term)
                }
            }
        }

        val state = rememberLazyListState()
        Column(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .florisScrollbar(state, isVertical = true),
                state = state,
            ) {
                item {
                    Column {
                        for (entry in DictateFloatingButtonAppScope.entries) {
                            JetPrefListItem(
                                modifier = Modifier.rippleClickable {
                                    coroutineScope.launch {
                                        prefs.dictate.floatingButtonAppScope.set(entry)
                                    }
                                },
                                icon = {
                                    RadioButton(selected = scope == entry, onClick = null)
                                },
                                text = stringRes(entry.labelRes()),
                            )
                        }
                        Text(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            text = stringRes(R.string.dictate__floating_button_apps_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalContentColor.current.copy(alpha = 0.72f),
                        )
                    }
                }
                if (scope != DictateFloatingButtonAppScope.ALL) {
                    item {
                        TextField(
                            modifier = Modifier.fillMaxWidth(),
                            value = searchTerm,
                            onValueChange = { searchTerm = it },
                            placeholder = {
                                Text(stringRes(R.string.dictate__floating_button_apps_search))
                            },
                            leadingIcon = {
                                Icon(imageVector = Icons.Default.Search, contentDescription = null)
                            },
                            singleLine = true,
                            shape = RectangleShape,
                            colors = TextFieldDefaults.colors(
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                disabledIndicatorColor = Color.Transparent,
                            ),
                        )
                    }
                    when {
                        filtered == null -> item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                        filtered.isEmpty() -> item {
                            Text(
                                modifier = Modifier.padding(16.dp),
                                text = stringRes(
                                    R.string.dictate__floating_button_apps_none,
                                    "search_term" to searchTerm.text,
                                ),
                                color = LocalContentColor.current.copy(alpha = 0.54f),
                            )
                        }
                        else -> items(filtered, key = { it.pkg }) { app ->
                            JetPrefListItem(
                                modifier = Modifier.rippleClickable {
                                    coroutineScope.launch {
                                        prefs.dictate.floatingButtonApps.set(apps.toggled(app.pkg))
                                    }
                                },
                                icon = {
                                    if (app.icon != null) {
                                        FlorisCanvasIcon(
                                            drawable = app.icon,
                                            modifier = Modifier.size(32.dp),
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.size(32.dp))
                                    }
                                },
                                text = app.label,
                                secondaryText = app.pkg,
                                singleLineSecondaryText = true,
                                trailing = {
                                    Checkbox(checked = app.pkg in selected, onCheckedChange = null)
                                },
                            )
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

/** The label shown for each mode. */
private fun DictateFloatingButtonAppScope.labelRes(): Int = when (this) {
    DictateFloatingButtonAppScope.ALL -> R.string.dictate__floating_button_apps_scope_all
    DictateFloatingButtonAppScope.ONLY_SELECTED -> R.string.dictate__floating_button_apps_scope_only
    DictateFloatingButtonAppScope.EXCEPT_SELECTED -> R.string.dictate__floating_button_apps_scope_except
}

@Composable
fun DictateAutoEnterAppsScreen() {
    val prefs by FlorisPreferenceStore
    DictateAppRulesScreen(
        R.string.dictate__auto_enter_apps_title,
        prefs.dictate.autoEnterRules,
        DictationAppRules::overrides,
        DictationAppRules::withRule,
        mapOf(
            null to R.string.dictate__auto_enter_app_default,
            true to R.string.dictate__auto_enter_app_enabled,
            false to R.string.dictate__auto_enter_app_disabled,
        ),
    )
}

@Composable
fun DictateVolumeDownAppsScreen() {
    val prefs by FlorisPreferenceStore
    val onlySelected by prefs.dictate.volumeDownShortcutOnlySelectedApps.collectAsState()
    DictateAppRulesScreen(
        R.string.dictation_shortcut_volume_down_apps_title,
        prefs.dictate.volumeDownShortcutAppRules,
        VolumeDownAppRules::overrides,
        VolumeDownAppRules::withRule,
        mapOf(
            VolumeDownAction.DEFAULT to R.string.dictation_shortcut_volume_down_app_default,
            VolumeDownAction.HOLD to R.string.dictation_shortcut_volume_down_app_hold,
            VolumeDownAction.TAP to R.string.dictation_shortcut_volume_down_app_tap,
            VolumeDownAction.LOWER_VOLUME to R.string.dictation_shortcut_volume_down_app_disabled,
        ),
        unconfiguredLabel = if (onlySelected) R.string.dictation_shortcut_volume_down_app_disabled
            else R.string.dictation_shortcut_volume_down_app_default,
        clearRule = true,
    ) {
        SwitchPreference(
            prefs.dictate.volumeDownShortcutOnlySelectedApps,
            title = stringRes(R.string.dictation_shortcut_volume_down_apps_allowlist_title),
            summary = stringRes(R.string.dictation_shortcut_volume_down_apps_allowlist_summary),
        )
    }
}

@Composable
private fun <T : Any, Rule : Any> DictateAppRulesScreen(
    @StringRes titleRes: Int,
    preference: PreferenceData<T>,
    rulesFor: (T) -> Map<String, Rule>,
    withRule: (T, String, Rule?) -> T,
    choices: Map<Rule?, Int>,
    @StringRes unconfiguredLabel: Int = R.string.dictate__auto_enter_app_default,
    clearRule: Boolean = false,
    header: @Composable () -> Unit = {},
) = FlorisScreen {
    title = stringRes(titleRes)
    scrollable = false

    content {
        val context = LocalContext.current
        val coroutineScope = rememberCoroutineScope()
        val settings by preference.collectAsState()
        val rules = rulesFor(settings)
        val initiallyConfigured = remember { rules.keys }
        val installed by produceState<List<InstalledApp>?>(null, context) {
            value = withContext(Dispatchers.IO) { loadInstalledApps(context, initiallyConfigured) }
                .sortedWith(compareBy({ it.pkg !in initiallyConfigured }, { it.label.lowercase() }))
        }
        var query by remember { mutableStateOf("") }
        var editing by remember { mutableStateOf<InstalledApp?>(null) }
        val term = query.trim()
        val filtered = installed?.filter { it.label.contains(term, ignoreCase = true) || it.pkg.contains(term, ignoreCase = true) }
        Column(Modifier.fillMaxSize()) {
            header()
            TextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringRes(R.string.dictate__floating_button_apps_search)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
            )
            when {
                filtered == null -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally).padding(16.dp))
                filtered.isEmpty() -> Text(
                    stringRes(R.string.dictate__floating_button_apps_none, "search_term" to query),
                    modifier = Modifier.padding(16.dp),
                )
                else -> LazyColumn(Modifier.weight(1f)) {
                    items(filtered, key = { it.pkg }) { app ->
                        JetPrefListItem(
                            modifier = Modifier.rippleClickable { editing = app },
                            icon = {
                                val icon = app.icon
                                if (icon != null) FlorisCanvasIcon(icon, Modifier.size(32.dp))
                                else Spacer(Modifier.size(32.dp))
                            },
                            text = app.label,
                            secondaryText = stringRes(choices[rules[app.pkg]] ?: unconfiguredLabel),
                        )
                    }
                }
            }
        }
        editing?.let { app ->
            fun choose(rule: Rule?) {
                editing = null
                coroutineScope.launch {
                    preference.set(withRule(preference.get(), app.pkg, rule))
                }
            }
            AlertDialog(
                onDismissRequest = { editing = null },
                title = { Text(app.label) },
                text = {
                    Column {
                        for ((choice, label) in choices) {
                            JetPrefListItem(
                                modifier = Modifier.rippleClickable { choose(choice) },
                                icon = { RadioButton(selected = rules[app.pkg] == choice, onClick = null) },
                                text = stringRes(label),
                            )
                        }
                    }
                },
                dismissButton = {
                    if (clearRule && app.pkg in rules) {
                        TextButton(onClick = { choose(null) }) {
                            Text(stringRes(R.string.dictation_shortcut_volume_down_clear_rule))
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { editing = null }) { Text(stringRes(android.R.string.cancel)) } },
            )
        }
    }
}

/** One row of the picker. [icon] is null when the system will not hand one over. */
private data class InstalledApp(
    val pkg: String,
    val label: String,
    val icon: Drawable?,
)

/**
 * Everything the user can pick between: apps with a launcher (or home) entry, plus [extraPackages] —
 * packages we already know the button has been used in, which may not be launchable at all.
 *
 * Both reads go through the `<queries>` filter in the manifest, so this is not "every installed app" and
 * is not meant to be: `QUERY_ALL_PACKAGES` is a restricted permission with its own Play declaration, and
 * a keyboard asking to enumerate the phone is exactly the thing this feature exists to avoid. A package
 * we are not allowed to resolve still gets a row, labelled by its package name.
 */
private fun loadInstalledApps(context: Context, extraPackages: Set<String>): List<InstalledApp> {
    val pm = context.packageManager
    val found = LinkedHashMap<String, InstalledApp>()
    val intents = listOf(
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
    )
    for (intent in intents) {
        val resolved = runCatching { pm.queryIntentActivities(intent, 0) }.getOrDefault(emptyList())
        for (info in resolved) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (found.containsKey(pkg)) continue
            found[pkg] = InstalledApp(
                pkg = pkg,
                label = runCatching { info.loadLabel(pm).toString() }.getOrNull()?.takeIf { it.isNotBlank() } ?: pkg,
                icon = runCatching { info.loadIcon(pm) }.getOrNull()?.takeIf { it.hasSize() },
            )
        }
    }
    for (pkg in extraPackages) {
        if (found.containsKey(pkg)) continue
        val appInfo = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull()
        found[pkg] = InstalledApp(
            pkg = pkg,
            label = appInfo
                ?.let { runCatching { pm.getApplicationLabel(it).toString() }.getOrNull() }
                ?.takeIf { it.isNotBlank() } ?: pkg,
            icon = appInfo?.let { runCatching { pm.getApplicationIcon(it) }.getOrNull() }?.takeIf { it.hasSize() },
        )
    }
    return found.values.toList()
}

/** FlorisCanvasIcon rasterizes into a bitmap of the drawable's intrinsic size, which must not be zero. */
private fun Drawable.hasSize(): Boolean = intrinsicWidth > 0 && intrinsicHeight > 0
