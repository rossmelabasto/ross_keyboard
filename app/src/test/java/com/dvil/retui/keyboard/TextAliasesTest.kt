package com.dvil.retui.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TextAliasesTest {
    private val prefs = FakeSharedPreferences()

    @Test
    fun editedLinesBecomeAliasesAndRoundTrip() {
        val kept = TextAliases.replaceFromText(
            prefs,
            """
            mail = someone@example.com
            ;name = Ana Pérez
            address = Calle 1\nCiudad
            broken line without separator
            bad name! = ignored
            empty =
            """.trimIndent()
        )

        assertEquals(3, kept)
        assertEquals("Calle 1\nCiudad", TextAliases.exact(prefs, ";address")!!.text)
        assertEquals("Ana Pérez", TextAliases.exact(prefs, ";NAME")!!.text)
        assertTrue(TextAliases.editableText(prefs).contains("address = Calle 1\\nCiudad"))
    }

    @Test
    fun prefixesListMatchingAliasesExactFirst() {
        TextAliases.replaceFromText(prefs, "mailwork = work@example.com\nmail = me@example.com\nphone = 123")

        assertEquals(listOf("mail", "mailwork"), TextAliases.matching(prefs, ";mail").map { it.name })
        assertEquals(3, TextAliases.matching(prefs, ";").size)
        assertTrue(TextAliases.matching(prefs, "mail").isEmpty())
        assertNull(TextAliases.exact(prefs, ";ma"))
    }

    @Test
    fun laterDuplicatesReplaceEarlierOnes() {
        TextAliases.replaceFromText(prefs, "mail = old@example.com\nMAIL = new@example.com")

        assertEquals(1, TextAliases.all(prefs).size)
        assertEquals("new@example.com", TextAliases.exact(prefs, ";mail")!!.text)
    }
}
