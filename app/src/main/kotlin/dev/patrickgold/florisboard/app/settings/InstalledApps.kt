/*
 * Copyright (C) 2026 DevEmperor (Dictate)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 */

package dev.patrickgold.florisboard.app.settings

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable

/** One row of the picker. [icon] is null when the system will not hand one over. */
internal data class InstalledApp(
    val pkg: String,
    val label: String,
    val icon: Drawable?,
)

/**
 * Everything the user can pick between: apps with a launcher (or home) entry, plus [extraPackages] —
 * explicitly selected or previously seen packages that may lack a launcher entry.
 *
 * Both reads go through the `<queries>` filter in the manifest. A saved package we can no longer resolve still gets a row, labelled by its package name.
 */
internal fun loadInstalledApps(context: Context, extraPackages: Set<String>): List<InstalledApp> {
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
