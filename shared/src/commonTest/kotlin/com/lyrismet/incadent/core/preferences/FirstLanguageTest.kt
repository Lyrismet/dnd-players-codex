package com.lyrismet.incadent.core.preferences

import kotlin.test.Test
import kotlin.test.assertEquals

class FirstLanguageTest {
    @Test
    fun `a fresh install takes the device language`() {
        assertEquals(AppLanguage.GERMAN, firstLanguage("de", upgrading = false))
        assertEquals(AppLanguage.ENGLISH, firstLanguage("en", upgrading = false))
    }

    @Test
    fun `an unknown device language falls back to english`() {
        assertEquals(AppLanguage.ENGLISH, firstLanguage("fr", upgrading = false))
    }

    @Test
    fun `an update keeps what the older version showed`() {
        assertEquals(AppLanguage.RUSSIAN, firstLanguage("de", upgrading = true))
        assertEquals(AppLanguage.RUSSIAN, firstLanguage("fr", upgrading = true))
        assertEquals(AppLanguage.ENGLISH, firstLanguage("en", upgrading = true))
    }
}
