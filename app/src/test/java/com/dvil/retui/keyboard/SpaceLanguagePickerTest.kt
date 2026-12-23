package com.dvil.retui.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SpaceLanguagePickerTest {
    private fun index(start: Int, drag: Float) = SpaceLanguagePicker.indexAfterDrag(start, drag, 100, 5)

    @Test
    fun spanishAndEnglishSitInTheMiddle() {
        val en = LanguagePackManager.ENGLISH_ID
        fun order(vararg ids: String) = SpaceLanguagePicker.centered(ids.toList()) { it }

        assertEquals(listOf("eo", en, "es-ES", "de-DE", "pt-BR"), order(en, "de-DE", "eo", "es-ES", "pt-BR"))
        assertEquals(listOf(en, "es-ES"), order(en, "es-ES"))
        assertEquals(listOf("de-DE", en), order(en, "de-DE"))
    }

    @Test
    fun releasingWithoutMovingKeepsTheActiveLanguage() {
        assertEquals(1, index(1, 0f))
        assertEquals(1, index(1, 30f))
        assertEquals(1, index(1, -30f))
    }

    @Test
    fun draggingMovesOneLanguagePerCell() {
        assertEquals(2, index(1, 100f))
        assertEquals(3, index(1, 200f))
        assertEquals(0, index(1, -100f))
    }

    @Test
    fun draggingPastTheEndsStopsAtTheLastLanguage() {
        assertEquals(4, index(1, 5000f))
        assertEquals(0, index(1, -5000f))
    }

    @Test
    fun theSettingSurvivesABackupAndRestore() {
        val source = FakeSharedPreferences()
        source.edit().putBoolean(KeyboardPrefs.KEY_LANGUAGES_ON_SPACE, false).apply()

        val restored = FakeSharedPreferences()
        KeyboardProfileBackup.importJson(restored, KeyboardProfileBackup.exportJson(source))

        assertFalse(restored.getBoolean(KeyboardPrefs.KEY_LANGUAGES_ON_SPACE, true))
    }
}
