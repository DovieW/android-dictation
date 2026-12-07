package dev.patrickgold.florisboard.dictate

import dev.patrickgold.florisboard.app.PreferenceJson
import dev.patrickgold.jetpref.datastore.model.PreferenceSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class DictationAppRules(val overrides: Map<String, Boolean> = emptyMap()) {
    fun enabledFor(packageName: String?, default: Boolean): Boolean =
        packageName?.let { overrides[it] } ?: default

    fun withRule(packageName: String, enabled: Boolean?): DictationAppRules =
        copy(overrides = if (enabled == null) overrides - packageName else overrides + (packageName to enabled))

    object Serializer : PreferenceSerializer<DictationAppRules> {
        override fun serialize(value: DictationAppRules): String =
            PreferenceJson.encode(Json.encodeToString(value))

        override fun deserialize(value: String): DictationAppRules = runCatching {
            Json.decodeFromString<DictationAppRules>(PreferenceJson.decode(value))
        }.getOrDefault(DictationAppRules())
    }
}
