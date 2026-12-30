package com.lyrismet.incadent.core.format

import com.lyrismet.incadent.core.preferences.AppLanguage
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class DateFormattingTest {
    @Test
    fun `toDisplayDate renders the day and genitive month and year in Russian`() {
        assertEquals("26 сентября 2026", LocalDateTime(2026, 9, 26, 10, 0).toDisplayDate(AppLanguage.RUSSIAN))
        assertEquals("1 января 2027", LocalDateTime(2027, 1, 1, 0, 0).toDisplayDate(AppLanguage.RUSSIAN))
    }

    @Test
    fun `toDisplayDate renders the month name first in English`() {
        assertEquals("September 26, 2026", LocalDateTime(2026, 9, 26, 10, 0).toDisplayDate(AppLanguage.ENGLISH))
    }

    @Test
    fun `toShortDisplayDate drops the year`() {
        assertEquals("12 июня", LocalDateTime(2026, 6, 12, 0, 0).toShortDisplayDate(AppLanguage.RUSSIAN))
        assertEquals("June 12", LocalDateTime(2026, 6, 12, 0, 0).toShortDisplayDate(AppLanguage.ENGLISH))
    }

    @Test
    fun `toDisplayTime pads hours and minutes to two digits`() {
        assertEquals("09:05", LocalDateTime(2026, 9, 26, 9, 5).toDisplayTime())
        assertEquals("23:59", LocalDateTime(2026, 9, 26, 23, 59).toDisplayTime())
    }

    @Test
    fun `toShortDayMonthUpper renders the day and short uppercase month`() {
        assertEquals("19 СЕНТ", LocalDate(2026, 9, 19).toShortDayMonthUpper(AppLanguage.RUSSIAN))
        assertEquals("1 МАЯ", LocalDate(2026, 5, 1).toShortDayMonthUpper(AppLanguage.RUSSIAN))
        assertEquals("SEP 19", LocalDate(2026, 9, 19).toShortDayMonthUpper(AppLanguage.ENGLISH))
    }

    @Test
    fun `the new languages put the day first with their own month names`() {
        val date = LocalDateTime(2026, 9, 26, 10, 0)
        assertEquals("26 de septiembre de 2026", date.toDisplayDate(AppLanguage.SPANISH))
        assertEquals("26 de setembro de 2026", date.toDisplayDate(AppLanguage.PORTUGUESE))
        assertEquals("26. September 2026", date.toDisplayDate(AppLanguage.GERMAN))
        assertEquals("26 września 2026", date.toDisplayDate(AppLanguage.POLISH))
        assertEquals("26 de setembro", date.toShortDisplayDate(AppLanguage.PORTUGUESE))
        assertEquals("26. September", date.toShortDisplayDate(AppLanguage.GERMAN))
    }

    @Test
    fun `the new languages shorten the month to three capitals after the day`() {
        val day = LocalDate(2026, 3, 19)
        assertEquals("19 MAR", day.toShortDayMonthUpper(AppLanguage.SPANISH))
        assertEquals("19 MAR", day.toShortDayMonthUpper(AppLanguage.PORTUGUESE))
        assertEquals("19. MÄR", day.toShortDayMonthUpper(AppLanguage.GERMAN))
        assertEquals("19 MAR", day.toShortDayMonthUpper(AppLanguage.POLISH))
    }

    @Test
    fun `a range writes what both days share once`() {
        val first = LocalDate(2026, 11, 28)
        val last = LocalDate(2026, 11, 29)
        assertEquals("28 ноября 2026", displayDateRange(first, first, AppLanguage.RUSSIAN))
        assertEquals("28–29 ноября 2026", displayDateRange(first, last, AppLanguage.RUSSIAN))
        assertEquals("28–29 listopada 2026", displayDateRange(first, last, AppLanguage.POLISH))
        assertEquals("November 28–29, 2026", displayDateRange(first, last, AppLanguage.ENGLISH))
        assertEquals("28.–29. November 2026", displayDateRange(first, last, AppLanguage.GERMAN))
        assertEquals("28–29 de noviembre de 2026", displayDateRange(first, last, AppLanguage.SPANISH))
    }

    @Test
    fun `a range over months or years names both`() {
        val first = LocalDate(2026, 11, 28)
        assertEquals("28 ноября – 2 декабря 2026", displayDateRange(first, LocalDate(2026, 12, 2), AppLanguage.RUSSIAN))
        assertEquals(
            "28 ноября 2026 – 28 ноября 2027",
            displayDateRange(first, LocalDate(2027, 11, 28), AppLanguage.RUSSIAN),
        )
    }
}
