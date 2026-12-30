package com.lyrismet.incadent.feature.campaign.data

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class ExampleDatesTest {
    private val file = """{"date":"2026-01-12T18:05"} {"date":"2026-01-19T09:02","at":"2026-01-19T09:46"}"""

    @Test
    fun `the last game is moved to today and the ones before keep their distance`() {
        assertEquals(
            """{"date":"2027-02-22T18:05"} {"date":"2027-03-01T09:02","at":"2027-03-01T09:46"}""",
            file.withDaysUpTo(LocalDateTime(2027, 3, 1, 12, 0)),
        )
    }

    @Test
    fun `before the hour of its last note the last game was yesterday`() {
        assertEquals(
            """{"date":"2027-02-21T18:05"} {"date":"2027-02-28T09:02","at":"2027-02-28T09:46"}""",
            file.withDaysUpTo(LocalDateTime(2027, 3, 1, 9, 45)),
        )
    }

    @Test
    fun `a device with its clock behind the file still gets today`() {
        assertEquals(
            """{"date":"2024-12-25T18:05"} {"date":"2025-01-01T09:02","at":"2025-01-01T09:46"}""",
            file.withDaysUpTo(LocalDateTime(2025, 1, 1, 10, 0)),
        )
    }
}
