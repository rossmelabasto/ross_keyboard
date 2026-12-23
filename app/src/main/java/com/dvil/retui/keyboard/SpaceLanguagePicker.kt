package com.dvil.retui.keyboard

import kotlin.math.roundToInt

/** Selection maths for the language picker that opens by holding the space bar. */
object SpaceLanguagePicker {
    /**
     * Picker order: Spanish in the middle, English on its left and the rest outwards, alternating
     * right and left, so the two everyday languages are the closest ones to the thumb.
     */
    fun <T> centered(languages: List<T>, id: (T) -> String): List<T> {
        val byPriority = languages.sortedBy { language ->
            when {
                id(language).substringBefore('-').equals("es", ignoreCase = true) -> 0
                id(language) == LanguagePackManager.ENGLISH_ID -> 1
                else -> 2
            }
        }
        val row = ArrayDeque<T>()
        byPriority.forEachIndexed { position, language ->
            if (position % 2 == 1) row.addFirst(language) else row.addLast(language)
        }
        return row.toList()
    }

    /**
     * The picker starts on the active language and follows the finger relative to where the hold
     * began, so releasing without moving never changes the language, wherever the bar was pressed.
     */
    fun indexAfterDrag(startIndex: Int, dragX: Float, cellWidth: Int, count: Int): Int {
        if (count <= 0) return 0
        val steps = if (cellWidth > 0) (dragX / cellWidth).roundToInt() else 0
        return (startIndex + steps).coerceIn(0, count - 1)
    }
}
