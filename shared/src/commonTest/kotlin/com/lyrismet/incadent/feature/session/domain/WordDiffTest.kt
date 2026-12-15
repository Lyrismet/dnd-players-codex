package com.lyrismet.incadent.feature.session.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class WordDiffTest {
    @Test
    fun `a replaced word is changed on both sides`() {
        val diff = wordDiff("Нашли руны, похоже на знак Кракена", "Нашли руны, это знак культа Кракена")
        assertEquals(
            "похоже на",
            diff.old
                .filter { it.changed }
                .joinToString("") { it.text }
                .trim(),
        )
        assertEquals("это культа", diff.new.filter { it.changed }.joinToString(" ") { it.text.trim() })
    }

    @Test
    fun `both sides read back as the text they came from`() {
        val diff = wordDiff("a b  c", "a c d")
        assertEquals("a b  c", diff.old.joinToString("") { it.text })
        assertEquals("a c d", diff.new.joinToString("") { it.text })
    }

    @Test
    fun `equal texts have no changed run`() {
        assertEquals(emptyList(), wordDiff("same text", "same text").new.filter { it.changed })
    }
}
