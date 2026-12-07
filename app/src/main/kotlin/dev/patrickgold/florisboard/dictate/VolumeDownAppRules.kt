package dev.patrickgold.florisboard.dictate

import dev.patrickgold.florisboard.app.PreferenceJson
import dev.patrickgold.jetpref.datastore.model.PreferenceSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

enum class VolumeDownAction { DEFAULT, HOLD, TAP, LOWER_VOLUME }

@Serializable
data class VolumeDownAppRules(val overrides: Map<String, VolumeDownAction> = emptyMap()) {
    fun actionFor(packageName: String?, onlySelected: Boolean, singleTap: Boolean): VolumeDownAction {
        return when (val action = packageName?.let(overrides::get)) {
            null -> if (onlySelected) VolumeDownAction.LOWER_VOLUME else globalAction(singleTap)
            VolumeDownAction.DEFAULT -> globalAction(singleTap)
            else -> action
        }
    }

    private fun globalAction(singleTap: Boolean): VolumeDownAction =
        if (singleTap) VolumeDownAction.TAP else VolumeDownAction.HOLD

    fun withRule(packageName: String, action: VolumeDownAction?): VolumeDownAppRules =
        copy(overrides = if (action == null) overrides - packageName else overrides + (packageName to action))

    object Serializer : PreferenceSerializer<VolumeDownAppRules> {
        override fun serialize(value: VolumeDownAppRules): String = PreferenceJson.encode(Json.encodeToString(value))

        override fun deserialize(value: String): VolumeDownAppRules = runCatching {
            Json.decodeFromString<VolumeDownAppRules>(PreferenceJson.decode(value))
        }.getOrElse {
            // Previous versions stored the per-app shortcut choice as a Boolean.
            VolumeDownAppRules(DictationAppRules.Serializer.deserialize(value).overrides.mapValues { (_, enabled) ->
                if (enabled) VolumeDownAction.DEFAULT else VolumeDownAction.LOWER_VOLUME
            })
        }
    }
}
