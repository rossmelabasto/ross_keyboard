package com.dvil.retui.keyboard

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * Text aliases: typing `;mail` offers the saved text (an e-mail address, a name, a phone
 * number…) in the suggestion strip, and SPACE right after a complete alias expands it.
 *
 * Aliases live only in the keyboard's private preferences, like the user dictionary, and are
 * part of the keyboard profile backup. They are never offered in password fields.
 */
internal object TextAliases {
    const val KEY = "typing.textAliases.v1"
    const val TRIGGER = ';'
    const val MAX_ALIASES = 200
    private const val MAX_NAME_LENGTH = 32
    private const val MAX_TEXT_LENGTH = 1_000
    private val NAME = Regex("[\\p{L}\\p{N}_-]{1,$MAX_NAME_LENGTH}")

    data class Alias(val name: String, val text: String)

    @Volatile private var cachedRaw: String? = null
    @Volatile private var cached: List<Alias> = emptyList()

    fun all(prefs: SharedPreferences): List<Alias> {
        val raw = prefs.getString(KEY, null)
        if (raw == cachedRaw) return cached
        val parsed = parse(raw)
        cachedRaw = raw
        cached = parsed
        return parsed
    }

    /** Aliases whose name starts with what follows the trigger in [token], exact match first. */
    fun matching(prefs: SharedPreferences, token: String): List<Alias> {
        if (token.isEmpty() || token[0] != TRIGGER) return emptyList()
        val query = token.substring(1)
        if (query.isNotEmpty() && !NAME.matches(query)) return emptyList()
        val lowered = query.lowercase()
        return all(prefs)
            .filter { it.name.lowercase().startsWith(lowered) }
            .sortedWith(compareBy<Alias>({ it.name.lowercase() != lowered }, { it.name.length }, { it.name }))
    }

    /** The alias named exactly by [token] (`;mail`), ignoring case. */
    fun exact(prefs: SharedPreferences, token: String): Alias? {
        if (token.length < 2 || token[0] != TRIGGER) return null
        val name = token.substring(1)
        return all(prefs).firstOrNull { it.name.equals(name, ignoreCase = true) }
    }

    /** One alias per line as `name = text`; line breaks inside the text are written as `\n`. */
    fun editableText(prefs: SharedPreferences): String =
        all(prefs).joinToString("\n") { "${it.name} = ${escape(it.text)}" }

    /** Replaces every alias with the valid `name = text` lines of [text]; returns how many were kept. */
    fun replaceFromText(prefs: SharedPreferences, text: String): Int {
        val byName = LinkedHashMap<String, Alias>()
        text.lineSequence().forEach { line ->
            val separator = line.indexOf('=')
            if (separator <= 0) return@forEach
            val name = line.substring(0, separator).trim().removePrefix(TRIGGER.toString())
            val value = unescape(line.substring(separator + 1).trim())
            if (!NAME.matches(name) || value.isEmpty() || value.length > MAX_TEXT_LENGTH) return@forEach
            byName[name.lowercase()] = Alias(name, value)
        }
        val aliases = byName.values.take(MAX_ALIASES)
        prefs.edit().putString(KEY, serialize(aliases)).apply()
        return aliases.size
    }

    internal fun parse(raw: String?): List<Alias> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val name = item.optString("name")
                val text = item.optString("text")
                if (NAME.matches(name) && text.isNotEmpty() && text.length <= MAX_TEXT_LENGTH) {
                    Alias(name, text)
                } else {
                    null
                }
            }.take(MAX_ALIASES)
        }.getOrDefault(emptyList())
    }

    internal fun serialize(aliases: List<Alias>): String {
        val array = JSONArray()
        aliases.forEach { array.put(JSONObject().put("name", it.name).put("text", it.text)) }
        return array.toString()
    }

    private fun escape(value: String): String = value.replace("\\", "\\\\").replace("\n", "\\n")

    private fun unescape(value: String): String {
        val out = StringBuilder(value.length)
        var index = 0
        while (index < value.length) {
            val char = value[index]
            if (char == '\\' && index + 1 < value.length) {
                when (value[index + 1]) {
                    'n' -> out.append('\n')
                    '\\' -> out.append('\\')
                    else -> out.append(char).append(value[index + 1])
                }
                index += 2
            } else {
                out.append(char)
                index++
            }
        }
        return out.toString()
    }
}
