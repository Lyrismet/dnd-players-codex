package com.lyrismet.incadent.feature.mention.domain

/** the [limit] records [bodies] mention most, equal ones in the order they first appear, deleted ones left out */
fun topMentions(
    bodies: List<String>,
    index: MentionIndex,
    limit: Int,
): List<MentionEntity> =
    bodies
        .flatMap { parseMentions(it, index) }
        .filterIsInstance<MentionSegment.Mention>()
        .map { it.entity }
        .filterNot { it is MentionEntity.DeletedMention }
        .groupBy { it.dedupeKey() }
        .values
        .sortedByDescending { it.size }
        .take(limit)
        .map { it.first() }
