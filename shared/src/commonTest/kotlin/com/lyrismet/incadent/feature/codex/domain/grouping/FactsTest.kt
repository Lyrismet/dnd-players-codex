package com.lyrismet.incadent.feature.codex.domain.grouping

import kotlin.test.Test
import kotlin.test.assertEquals

class FactsTest {
    @Test
    fun `facts survive encoding and decoding`() {
        val facts = listOf("fears fire", "owes the guild")
        assertEquals(facts, decodeFacts(facts.encodeFacts()))
        assertEquals("", emptyList<String>().encodeFacts())
        assertEquals(emptyList(), decodeFacts(""))
    }

    @Test
    fun `blank lines are no facts`() {
        assertEquals(listOf("a", "b"), decodeFacts("a\n\n  \nb"))
    }

    @Test
    fun `a fact already known in any letter case is not added again`() {
        val facts = listOf("Fears fire")
        assertEquals(facts, facts.withFact("fears FIRE"))
        assertEquals(facts, facts.withFact("   "))
        assertEquals(listOf("Fears fire", "Hates elves"), facts.withFact(" Hates elves "))
        // a long text typed in several lines stays one fact
        assertEquals(listOf("Fears fire", "Hates elves"), decodeFacts(facts.withFact("Hates\nelves").encodeFacts()))
    }

    @Test
    fun `a rewritten fact keeps its place`() {
        val list = listOf("one", "two", "three")
        assertEquals(listOf("one", "2", "three"), list.withFact("2", replacing = "two"))
        assertEquals(listOf("one", "Two", "three"), list.withFact("Two", replacing = "two"))
        assertEquals(listOf("one", "three"), list.withFact("three", replacing = "two"))
        assertEquals(list, list.withFact(" ", replacing = "two"))
        // the fact is gone meanwhile, the typed text is not lost
        assertEquals(list + "2", list.withFact("2", replacing = "gone"))
    }

    @Test
    fun `the undo of a rewritten or removed fact keeps what was added since`() {
        val before = listOf("one", "two")
        val rewritten = listOf("one", "2")
        assertEquals(before, rewritten.undoFactChange(before, rewritten))
        assertEquals(before + "new", (rewritten + "new").undoFactChange(before, rewritten))
        assertEquals(listOf("one", "new", "two"), listOf("one", "new").undoFactChange(before, listOf("one")))
    }

    @Test
    fun `a second tap or the removal of the edited fact frees the field`() {
        val editing = FactDraft().tapped("one")
        assertEquals(FactDraft("one", "one"), editing)
        assertEquals(FactDraft(), editing.tapped("one"))
        assertEquals(FactDraft(), editing.removed("one"))
        assertEquals(editing, editing.removed("two"))
    }
}
