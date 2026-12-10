package com.lyrismet.incadent.feature.mention.domain

import com.lyrismet.incadent.domain.model.EntityKind
import kotlin.test.Test
import kotlin.test.assertEquals

class MentionGlobalTokenTest {
    private val origins = mapOf(MentionRef(EntityKind.NPC, 12) to "a1b2", MentionRef(EntityKind.SPECIES, 4) to "f00d")

    @Test
    fun `a note goes to the room with global keys and comes back with the local ids`() {
        val local = "met @[Bob|n:12] and @[Wolf|s:4|3]"
        val global = globalizeMentionTokens(local) { origins[it] }
        assertEquals("met @[Bob|n:~a1b2] and @[Wolf|s:~f00d|3]", global)
        val back =
            localizeMentionTokens(global) { kind, key ->
                origins.entries
                    .find {
                        it.value == key &&
                            it.key.type == kind
                    }?.key
                    ?.id
            }
        assertEquals(local, back)
    }

    @Test
    fun `a gone record and a record without a key keep their token`() {
        assertEquals("@[Bob|n:0] @[Ann|n:7]", globalizeMentionTokens("@[Bob|n:0] @[Ann|n:7]") { origins[it] })
    }

    @Test
    fun `a note that comes before its record waits as a question tag and links once the record arrives`() {
        val waiting = localizeMentionTokens("hi @[Bob|n:~a1b2]") { _, _ -> null }
        assertEquals("hi @[Bob|n:~a1b2]", waiting)
        assertEquals(listOf(MentionRef(EntityKind.NPC, UNKNOWN_RECORD_ID)), mentionRefsIn(waiting))
        assertEquals("hi Bob", displayMentionText(waiting))
        assertEquals("hi @[Bob|n:30]", localizeMentionTokens(waiting) { _, key -> if (key == "a1b2") 30L else null })
    }

    @Test
    fun `the key is looked up under the kind of its token`() {
        val out = localizeMentionTokens("@[Inn|l:~a1b2]") { kind, _ -> if (kind == EntityKind.LOCATION) 5L else null }
        assertEquals("@[Inn|l:5]", out)
    }

    @Test
    fun `an import keeps a waiting key`() {
        assertEquals("@[Bob|n:~a1b2]", remapMentionTokens("@[Bob|n:~a1b2]") { 9L })
    }

    @Test
    fun `an edit that cuts into a waiting token removes the whole token`() {
        assertEquals("hi  there", withoutBrokenTokens("hi @[Bob|n:~a1b2 there"))
        assertEquals("hi @[Bob|n:~a1b2]", withoutBrokenTokens("hi @[Bob|n:~a1b2]"))
    }
}
