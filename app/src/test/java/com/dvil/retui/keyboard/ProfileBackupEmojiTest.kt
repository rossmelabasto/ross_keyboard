package com.dvil.retui.keyboard

import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileBackupEmojiTest {
    @Test
    fun recentEmojiSurviveABackupAndRestore() {
        val source = FakeSharedPreferences()
        listOf("🍕", "😂", "👍").forEach { EmojiRecentsStore.record(source, it) }

        val restored = FakeSharedPreferences()
        KeyboardProfileBackup.importJson(restored, KeyboardProfileBackup.exportJson(source))

        assertEquals(listOf("👍", "😂", "🍕"), EmojiRecentsStore.items(restored))
    }
}
