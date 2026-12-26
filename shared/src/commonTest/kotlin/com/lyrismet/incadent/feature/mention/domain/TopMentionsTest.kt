package com.lyrismet.incadent.feature.mention.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class TopMentionsTest {
    private val places = List(8) { MentionEntity.LocationMention(it + 1L, "Place $it") }
    private val index = MentionIndex(places)

    private fun top(vararg bodies: String) = topMentions(bodies.toList(), index, limit = 6).map { it.name }

    @Test
    fun `the most mentioned come first and equal ones keep their first place`() {
        val (a, b, c) = places.map { it.token() }

        assertEquals(listOf("Place 2", "Place 0", "Place 1"), top("$a then $c", "$b and $c $c"))
    }

    @Test
    fun `only six are left`() {
        val bodies = places.map { it.token() } + places.last().token()

        assertEquals(
            listOf("Place 7", "Place 0", "Place 1", "Place 2", "Place 3", "Place 4"),
            top(*bodies.toTypedArray()),
        )
    }

    @Test
    fun `a mention whose record is gone is left out`() {
        val gone = MentionEntity.LocationMention(99, "Gone").token()

        assertEquals(listOf("Place 0"), top("$gone $gone ${places.first().token()}"))
    }
}
