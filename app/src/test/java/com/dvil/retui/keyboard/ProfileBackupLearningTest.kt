package com.dvil.retui.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProfileBackupLearningTest {
    @Test
    fun learnedDataSurvivesABackupAndRestore() {
        val source = FakeSharedPreferences()
        source.edit()
            .putString(LocalDictionary.KEY_NGRAMS_JSON, """[{"words":["buenos","dias"],"count":3}]""")
            .putString(LocalDictionary.KEY_TAP_OFFSETS_JSON, """{"a":[1.5,-2.0]}""")
            .putString("language.words.es-ES", """[{"word":"lilarch","frequency":4}]""")
            .apply()

        val restored = FakeSharedPreferences()
        restored.edit().putString("language.words.de-DE", """[{"word":"alt"}]""").apply()
        KeyboardProfileBackup.importJson(restored, KeyboardProfileBackup.exportJson(source))

        assertEquals(source.getString(LocalDictionary.KEY_NGRAMS_JSON, null), restored.getString(LocalDictionary.KEY_NGRAMS_JSON, null))
        assertEquals(source.getString(LocalDictionary.KEY_TAP_OFFSETS_JSON, null), restored.getString(LocalDictionary.KEY_TAP_OFFSETS_JSON, null))
        assertEquals(source.getString("language.words.es-ES", null), restored.getString("language.words.es-ES", null))
        assertNull("words of packs missing from the profile are replaced too", restored.getString("language.words.de-DE", null))
    }
}
