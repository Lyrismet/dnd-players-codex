package com.lyrismet.incadent.feature.codex.domain.grouping

private const val FACT_SEPARATOR = '\n'

/** the facts as the text a column stores, one per line */
fun List<String>.encodeFacts(): String = joinToString(FACT_SEPARATOR.toString())

/** reads what [encodeFacts] wrote, a blank line is no fact */
fun decodeFacts(raw: String): List<String> =
    if (raw.isEmpty()) emptyList() else raw.split(FACT_SEPARATOR).map { it.trim() }.filter { it.isNotEmpty() }

/**
 * the list with [fact] in the place of [replacing], or at the end when there is nothing to replace. A fact the list
 * already has (any letter case) is not added again.
 */
fun List<String>.withFact(
    fact: String,
    replacing: String? = null,
): List<String> {
    val clean = fact.trim().replace(FACT_SEPARATOR, ' ')
    val at = indexOf(replacing)
    val others = if (at < 0) this else filterIndexed { index, _ -> index != at }
    return when {
        clean.isEmpty() -> this
        others.any { it.equals(clean, ignoreCase = true) } -> others
        at < 0 -> others + clean
        else -> others.take(at) + clean + others.drop(at)
    }
}

/** takes back the change of one fact from [before] to [after], what was written to the list since then stays */
fun List<String>.undoFactChange(
    before: List<String>,
    after: List<String>,
): List<String> {
    val taken = before.firstOrNull { it !in after }
    return when {
        this == after -> before
        taken == null -> this
        else -> withFact(taken, replacing = after.firstOrNull { it !in before })
    }
}

/** the field of the facts: what is typed and the fact it was opened from, null while a new one is typed */
data class FactDraft(
    val text: String = "",
    val editing: String? = null,
) {
    /** a tap puts the fact in the field, a second tap leaves it as it was */
    fun tapped(fact: String) = if (editing == fact) FactDraft() else FactDraft(fact, fact)

    fun removed(fact: String) = if (editing == fact) FactDraft() else this
}
