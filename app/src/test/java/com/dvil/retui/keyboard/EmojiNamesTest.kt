package com.dvil.retui.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EmojiNamesTest {
    private val spanish = EmojiNames.parse(
        """
        😀	cara sonriendo|cara|sonrisa
        😂	cara llorando de risa|cara|felicidad|lágrima|risa
        🤣	cara revolviéndose de la risa|cara|risa|suelo
        😎	cara con gafas de sol|cara|gafas|sol
        ❤️	corazón rojo|corazón|emoción|rojo
        💘	corazón con flecha|corazón|flecha
        🍄	champiñón|hongo|pizza|seta
        🍕	pizza|porción|restaurante
        """.trimIndent()
    )

    @Test
    fun searchMatchesKeywordPrefixesWithoutDiacritics() {
        assertEquals(listOf("😂", "🤣"), EmojiNames.search(listOf(spanish), "risa", emptyList(), 6))
        assertTrue("❤️" in EmojiNames.search(listOf(spanish), "corazon", emptyList(), 6))
        assertEquals(listOf("🍕", "🍄"), EmojiNames.search(listOf(spanish), "piz", emptyList(), 6))
    }

    @Test
    fun recentEmojiWinTies() {
        assertEquals("🤣", EmojiNames.search(listOf(spanish), "risa", listOf("🤣"), 6).first())
    }

    @Test
    fun wordSuggestionsNeedAStrongMatch() {
        assertEquals(listOf("🍕"), EmojiNames.forWord(listOf(spanish), "pizza", emptyList(), 2))
        assertEquals(listOf("😂", "🤣"), EmojiNames.forWord(listOf(spanish), "risa", emptyList(), 2))
        assertTrue(EmojiNames.forWord(listOf(spanish), "cara", emptyList(), 2).isEmpty())
    }

    @Test
    fun bundledTablesParse() {
        listOf("en", "es", "de", "pt").forEach { language ->
            val file = File("src/main/assets/emoji/$language.tsv")
            val index = EmojiNames.parse(file.readText())
            assertTrue("$language has entries", index.size > 1_500)
        }
    }
}
