package com.lyrismet.incadent.core.share

import kotlin.test.Test
import kotlin.test.assertEquals

class FittingRowsTest {
    @Test
    fun `every row stays while they fit`() {
        assertEquals(3, fittingCount(listOf(10, 10, 10), max = 30, more = 8))
        assertEquals(0, fittingCount(emptyList(), max = 30, more = 8))
    }

    @Test
    fun `the line about the rest takes its place from the rows`() {
        assertEquals(2, fittingCount(listOf(10, 10, 10, 10), max = 30, more = 8))
        assertEquals(1, fittingCount(listOf(10, 20, 10), max = 30, more = 8))
    }
}
