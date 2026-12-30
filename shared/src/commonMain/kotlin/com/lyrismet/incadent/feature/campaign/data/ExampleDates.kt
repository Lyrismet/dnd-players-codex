package com.lyrismet.incadent.feature.campaign.data

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus

private val DATE_TIME = Regex("""(\d{4}-\d{2}-\d{2})(T\d{2}:\d{2}(?::\d{2})?)""")

/**
 * moves every day of an example file by the same number of days, so the last game in it is played today. Early in the
 * day it was yesterday, a note written now must not come before the ones already there
 */
internal fun String.withDaysUpTo(now: LocalDateTime): String {
    val latest = DATE_TIME.findAll(this).maxOfOrNull { LocalDateTime.parse(it.value) } ?: return this
    val lastDay = if (latest.time <= now.time) now.date else now.date.minus(1, DateTimeUnit.DAY)
    val days = latest.date.daysUntil(lastDay)
    return replace(DATE_TIME) { match ->
        val (day, time) = match.destructured
        LocalDate.parse(day).plus(days, DateTimeUnit.DAY).toString() + time
    }
}
