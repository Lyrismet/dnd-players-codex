package com.lyrismet.incadent.feature.mention.domain

import com.lyrismet.incadent.domain.model.EntityKind

// no row ever gets id 0, so a token pointing there reads as the "?" tag of a record that is gone
const val UNKNOWN_RECORD_ID = 0L

/** moves every token to the id [newId] gives it, a record it knows nothing about becomes a "?" tag, the count stays */
fun remapMentionTokens(
    body: String,
    newId: (MentionRef) -> Long?,
): String =
    TOKEN_REGEX.replace(body) { match ->
        // a key still waiting for its record is no local id, it keeps waiting
        if (match.groupValues[ID_GROUP].startsWith(GLOBAL_PREFIX)) return@replace match.value
        match.withId((newId(match.toRef()) ?: UNKNOWN_RECORD_ID).toString())
    }

/** every record a note body points at, in order and with repeats */
fun mentionRefsIn(body: String): List<MentionRef> = TOKEN_REGEX.findAll(body).map { it.toRef() }.toList()

// marks a token that holds a global key instead of a local id
internal const val GLOBAL_PREFIX = "~"

/** the note as a room carries it, every token pointing at its record's global key, one without a key stays as it is */
fun globalizeMentionTokens(
    body: String,
    originOf: (MentionRef) -> String?,
): String =
    TOKEN_REGEX.replace(body) { match ->
        val origin = match.toRef().takeIf { it.id != UNKNOWN_RECORD_ID }?.let(originOf)
        if (origin.isNullOrEmpty()) match.value else match.withId(GLOBAL_PREFIX + origin)
    }

/** the note from a room with local ids, a key whose record has not arrived yet waits in the token as a "?" tag */
fun localizeMentionTokens(
    body: String,
    idOf: (EntityKind, String) -> Long?,
): String =
    TOKEN_REGEX.replace(body) { match ->
        val key = match.groupValues[ID_GROUP]
        val id = if (key.startsWith(GLOBAL_PREFIX)) idOf(match.toRef().type, key.removePrefix(GLOBAL_PREFIX)) else null
        if (id == null) match.value else match.withId(id.toString())
    }

private fun MatchResult.withId(id: String): String {
    val count = groupValues[QUANTITY_GROUP].let { if (it.isEmpty()) "" else "|$it" }
    return "@[${groupValues[NAME_GROUP]}|${toRef().type.code()}:$id$count]"
}
