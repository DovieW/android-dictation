package dev.patrickgold.florisboard.dictate

import kotlin.test.Test
import kotlin.test.assertEquals

class VolumeDownAppRulesTest {
    @Test
    fun `the four per-app rules can coexist`() {
        val rules = VolumeDownAppRules(
            mapOf(
                "test.default" to VolumeDownAction.DEFAULT,
                "test.hold" to VolumeDownAction.HOLD,
                "test.tap" to VolumeDownAction.TAP,
                "test.volume" to VolumeDownAction.LOWER_VOLUME,
            ),
        )
        assertEquals(VolumeDownAction.TAP, rules.actionFor("test.default", true, true))
        assertEquals(VolumeDownAction.HOLD, rules.actionFor("test.default", true, false))
        assertEquals(VolumeDownAction.HOLD, rules.actionFor("test.hold", true, true))
        assertEquals(VolumeDownAction.TAP, rules.actionFor("test.tap", true, false))
        assertEquals(VolumeDownAction.LOWER_VOLUME, rules.actionFor("test.volume", false, true))
        assertEquals(VolumeDownAction.LOWER_VOLUME, rules.actionFor("test.other", true, true))
        assertEquals(VolumeDownAction.HOLD, rules.actionFor("test.other", false, false))
        assertEquals(VolumeDownAction.LOWER_VOLUME, rules.withRule("test.hold", null).actionFor("test.hold", true, true))
        assertEquals(rules, VolumeDownAppRules.Serializer.deserialize(VolumeDownAppRules.Serializer.serialize(rules)))
    }

    @Test
    fun `older include and exclude choices keep their behavior`() {
        val old = DictationAppRules(mapOf("test.yes" to true, "test.no" to false))
        val rules = VolumeDownAppRules.Serializer.deserialize(DictationAppRules.Serializer.serialize(old))
        assertEquals(VolumeDownAction.TAP, rules.actionFor("test.yes", true, true))
        assertEquals(VolumeDownAction.HOLD, rules.actionFor("test.yes", true, false))
        assertEquals(VolumeDownAction.LOWER_VOLUME, rules.actionFor("test.no", false, true))
    }
}
