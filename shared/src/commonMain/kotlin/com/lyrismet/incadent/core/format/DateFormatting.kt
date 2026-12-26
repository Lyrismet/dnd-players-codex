package com.lyrismet.incadent.core.format

import com.lyrismet.incadent.core.preferences.AppLanguage
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

private val RUSSIAN_GENITIVE_MONTHS =
    listOf(
        "января",
        "февраля",
        "марта",
        "апреля",
        "мая",
        "июня",
        "июля",
        "августа",
        "сентября",
        "октября",
        "ноября",
        "декабря",
    )

private val ENGLISH_MONTHS =
    listOf(
        "January",
        "February",
        "March",
        "April",
        "May",
        "June",
        "July",
        "August",
        "September",
        "October",
        "November",
        "December",
    )

private val RUSSIAN_SHORT_MONTHS_UPPER =
    listOf("ЯНВ", "ФЕВ", "МАР", "АПР", "МАЯ", "ИЮН", "ИЮЛ", "АВГ", "СЕНТ", "ОКТ", "НОЯБ", "ДЕК")

private val SPANISH_MONTHS =
    listOf(
        "enero",
        "febrero",
        "marzo",
        "abril",
        "mayo",
        "junio",
        "julio",
        "agosto",
        "septiembre",
        "octubre",
        "noviembre",
        "diciembre",
    )

private val PORTUGUESE_MONTHS =
    listOf(
        "janeiro",
        "fevereiro",
        "março",
        "abril",
        "maio",
        "junho",
        "julho",
        "agosto",
        "setembro",
        "outubro",
        "novembro",
        "dezembro",
    )

private val GERMAN_MONTHS =
    listOf(
        "Januar",
        "Februar",
        "März",
        "April",
        "Mai",
        "Juni",
        "Juli",
        "August",
        "September",
        "Oktober",
        "November",
        "Dezember",
    )

private val POLISH_GENITIVE_MONTHS =
    listOf(
        "stycznia",
        "lutego",
        "marca",
        "kwietnia",
        "maja",
        "czerwca",
        "lipca",
        "sierpnia",
        "września",
        "października",
        "listopada",
        "grudnia",
    )

private const val SHORT_MONTH_LENGTH = 3

private fun AppLanguage.monthNames(): List<String> =
    when (this) {
        AppLanguage.RUSSIAN -> RUSSIAN_GENITIVE_MONTHS
        AppLanguage.ENGLISH -> ENGLISH_MONTHS
        AppLanguage.SPANISH -> SPANISH_MONTHS
        AppLanguage.PORTUGUESE -> PORTUGUESE_MONTHS
        AppLanguage.GERMAN -> GERMAN_MONTHS
        AppLanguage.POLISH -> POLISH_GENITIVE_MONTHS
    }

/** "26 сентября 2026" or "September 26, 2026" - the date format used throughout the session diary */
fun LocalDateTime.toDisplayDate(language: AppLanguage): String = date.toDisplayDate(language)

private fun LocalDate.toDisplayDate(language: AppLanguage): String =
    when (language) {
        AppLanguage.ENGLISH -> "${toShortDisplayDate(language)}, $year"
        AppLanguage.SPANISH, AppLanguage.PORTUGUESE -> "${toShortDisplayDate(language)} de $year"
        AppLanguage.RUSSIAN, AppLanguage.GERMAN, AppLanguage.POLISH -> "${toShortDisplayDate(language)} $year"
    }

/** "09:41" - the timestamp shown next to each entry in a session's feed */
fun LocalDateTime.toDisplayTime(): String {
    val hour = this.hour.toString().padStart(2, '0')
    val minute = this.minute.toString().padStart(2, '0')
    return "$hour:$minute"
}

/** "19 СЕНТ" or "SEP 19" - the day-separator label between a multi-day session's meetings */
fun LocalDate.toShortDayMonthUpper(language: AppLanguage): String {
    val short = language.monthNames()[month.ordinal].take(SHORT_MONTH_LENGTH).uppercase()
    return when (language) {
        AppLanguage.RUSSIAN -> "$day ${RUSSIAN_SHORT_MONTHS_UPPER[month.ordinal]}"
        AppLanguage.ENGLISH -> "$short $day"
        AppLanguage.GERMAN -> "$day. $short"
        AppLanguage.SPANISH, AppLanguage.PORTUGUESE, AppLanguage.POLISH -> "$day $short"
    }
}

/** "12 июня" or "June 12" - the date without the year, for a compact meta label */
fun LocalDateTime.toShortDisplayDate(language: AppLanguage): String = date.toShortDisplayDate(language)

private fun LocalDate.toShortDisplayDate(language: AppLanguage): String {
    val name = language.monthNames()[month.ordinal]
    return when (language) {
        AppLanguage.ENGLISH -> "$name $day"
        AppLanguage.SPANISH, AppLanguage.PORTUGUESE -> "$day de $name"
        AppLanguage.GERMAN -> "$day. $name"
        AppLanguage.RUSSIAN, AppLanguage.POLISH -> "$day $name"
    }
}

/** "28-29 ноября 2026" or "28 ноября - 2 декабря 2026", one date when both days are the same */
fun displayDateRange(
    first: LocalDate,
    last: LocalDate,
    language: AppLanguage,
): String {
    val end = last.toDisplayDate(language)
    return when {
        first == last -> end
        first.year != last.year -> "${first.toDisplayDate(language)} – $end"
        first.month != last.month -> "${first.toShortDisplayDate(language)} – $end"
        // the month comes before the day only in English
        language == AppLanguage.ENGLISH -> "${first.toShortDisplayDate(language)}–${last.day}, ${last.year}"
        language == AppLanguage.GERMAN -> "${first.day}.–$end"
        else -> "${first.day}–$end"
    }
}
