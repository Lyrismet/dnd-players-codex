package com.lyrismet.incadent.feature.campaign.data.remote.sync

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlin.time.Instant

/** a clock time of this device goes out as a moment in UTC, so a player in another time zone reads it on their clock */
internal fun momentOut(
    value: JsonPrimitive,
    zone: TimeZone,
): JsonPrimitive {
    val text = value.contentOrNull ?: return value
    return runCatching { JsonPrimitive(LocalDateTime.parse(text).toInstant(zone).toString()) }.getOrDefault(value)
}

/** a moment from the room on this device's clock, a document written before moments travelled keeps its time */
internal fun momentIn(
    value: JsonPrimitive,
    zone: TimeZone,
): JsonPrimitive {
    val text = value.contentOrNull ?: return value
    return runCatching { JsonPrimitive(Instant.parse(text).toLocalDateTime(zone).toString()) }.getOrDefault(value)
}
