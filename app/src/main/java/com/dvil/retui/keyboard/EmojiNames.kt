package com.dvil.retui.keyboard

import android.content.Context
import java.text.Normalizer
import java.util.Locale

/**
 * Emoji names and keywords from Unicode CLDR (assets/emoji/<lang>.tsv, built by
 * tools/build_emoji_names.py). They power two things:
 *
 * - `:query` search: typing `:risa` or `:laugh` offers matching emoji in the suggestion strip.
 * - word suggestions: finishing "pizza" can offer 🍕 next to the word suggestions.
 *
 * Matching ignores case and diacritics. Ties go to the user's recent emoji, then CLDR order.
 */
internal class EmojiNameIndex(entries: List<Pair<String, List<String>>>) {
    private class Entry(val emoji: String, val order: Int, val keywords: List<String>, val words: List<String>)

    private val entries: List<Entry> = entries.mapIndexed { index, (emoji, keywords) ->
        val folded = keywords.map(::foldEmojiKeyword).filter { it.isNotEmpty() }.distinct()
        Entry(emoji, index, folded, folded.flatMap { it.split(' ') }.filter { it.isNotEmpty() }.distinct())
    }

    val size: Int get() = entries.size

    /** Emoji whose keywords start with [query], best match first; a score of 0 is an exact name. */
    fun search(query: String): List<Pair<String, Int>> {
        val q = foldEmojiKeyword(query)
        if (q.isEmpty()) return emptyList()
        return entries.mapNotNull { entry ->
            val score = when {
                entry.keywords.firstOrNull() == q -> 0
                entry.keywords.any { it == q } -> 1
                entry.keywords.firstOrNull()?.startsWith(q) == true -> 2
                entry.keywords.any { it.startsWith(q) } -> 3
                entry.words.any { it.startsWith(q) } -> 4
                else -> return@mapNotNull null
            }
            entry.emoji to (score * 100_000 + entry.order)
        }
    }

    /** Emoji named by a whole typed word ("pizza", "corazón"), best match first. */
    fun forWord(word: String): List<Pair<String, Int>> {
        val w = foldEmojiKeyword(word)
        if (w.length < 3) return emptyList()
        return entries.mapNotNull { entry ->
            val name = entry.keywords.firstOrNull() ?: return@mapNotNull null
            val score = when {
                name == w -> 0
                name.startsWith("$w ") && entry.keywords.any { it == w } -> 1
                entry.keywords.any { it == w } -> 2
                else -> return@mapNotNull null
            }
            entry.emoji to (score * 100_000 + entry.order)
        }
    }
}

internal object EmojiNames {
    private const val ENGLISH = "en"
    private const val MAX_WORD_MATCHES = 3
    private val loaded = HashMap<String, EmojiNameIndex?>()

    /** Indexes for the active language (when bundled) and English, without duplicates. */
    fun indexes(context: Context, languageTag: String?): List<EmojiNameIndex> {
        val language = languageTag?.let { Locale.forLanguageTag(it).language }?.takeIf { it.isNotBlank() }
        return listOfNotNull(language, ENGLISH).distinct().mapNotNull { index(context, it) }
    }

    fun search(indexes: List<EmojiNameIndex>, query: String, recents: List<String>, limit: Int): List<String> =
        rank(indexes.flatMap { it.search(query) }, recents, limit)

    /**
     * Only clear matches, so ordinary words do not flood the strip: an emoji named exactly by the
     * word ("pizza" -> 🍕), otherwise any match as long as the word points at three emoji or fewer
     * ("risa" -> 😂 🤣). Broad words such as "cara" (dozens of faces) offer nothing.
     */
    fun forWord(indexes: List<EmojiNameIndex>, word: String, recents: List<String>, limit: Int): List<String> {
        val all = indexes.flatMap { it.forWord(word) }
        val exact = all.filter { it.second < 100_000 }
        val pool = when {
            exact.isNotEmpty() -> exact
            all.map { it.first }.distinct().size <= MAX_WORD_MATCHES -> all
            else -> emptyList()
        }
        return rank(pool, recents, limit)
    }

    internal fun parse(text: String): EmojiNameIndex = EmojiNameIndex(
        text.lineSequence().mapNotNull { line ->
            val tab = line.indexOf('\t')
            if (tab <= 0) return@mapNotNull null
            line.substring(0, tab) to line.substring(tab + 1).split('|')
        }.toList()
    )

    private fun rank(scored: List<Pair<String, Int>>, recents: List<String>, limit: Int): List<String> {
        val best = HashMap<String, Int>()
        scored.forEach { (emoji, score) -> best[emoji] = minOf(best[emoji] ?: Int.MAX_VALUE, score) }
        val recentRank = recents.withIndex().associate { it.value to it.index }
        return best.entries
            .sortedWith(
                compareBy<Map.Entry<String, Int>> { it.value / 100_000 }
                    .thenBy { recentRank[it.key] ?: Int.MAX_VALUE }
                    .thenBy { it.value % 100_000 }
            )
            .take(limit)
            .map { it.key }
    }

    @Synchronized
    private fun index(context: Context, language: String): EmojiNameIndex? = loaded.getOrPut(language) {
        runCatching {
            context.assets.open("emoji/$language.tsv").bufferedReader().use { parse(it.readText()) }
        }.getOrNull()
    }
}

/** Lower-case, without diacritics, single-spaced: "Corazón  Rojo" -> "corazon rojo". */
internal fun foldEmojiKeyword(value: String): String {
    val decomposed = Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
    val out = StringBuilder(decomposed.length)
    decomposed.forEach { char ->
        if (Character.getType(char) != Character.NON_SPACING_MARK.toInt()) out.append(char)
    }
    return out.toString().trim().replace(Regex("\\s+"), " ")
}
