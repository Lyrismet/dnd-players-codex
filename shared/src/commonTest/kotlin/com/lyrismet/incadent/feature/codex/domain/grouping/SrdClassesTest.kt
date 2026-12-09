package com.lyrismet.incadent.feature.codex.domain.grouping

import com.lyrismet.incadent.core.preferences.AppLanguage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SrdClassesTest {
    @Test
    fun `nothing typed lists all twelve classes sorted by name`() {
        val russian = srdClassesMatching("", AppLanguage.RUSSIAN).map { it.names.ru }
        assertEquals(12, russian.size)
        assertEquals(russian.sorted(), russian)
        val english = srdClassesMatching("  ", AppLanguage.ENGLISH).map { it.names.en }
        assertEquals(english.sorted(), english)
    }

    @Test
    fun `a typed part matches in either language ignoring case`() {
        assertEquals(listOf("Паладин"), srdClassesMatching("пал", AppLanguage.RUSSIAN).map { it.names.ru })
        assertEquals(listOf("Паладин"), srdClassesMatching("PALAD", AppLanguage.RUSSIAN).map { it.names.ru })
    }

    @Test
    fun `an unknown class matches nothing`() {
        assertTrue(srdClassesMatching("Иллюзионист", AppLanguage.RUSSIAN).isEmpty())
    }

    @Test
    fun `a class of the srd is known in both languages`() {
        assertTrue(isSrdClass("воин"))
        assertTrue(isSrdClass(" Fighter "))
        assertFalse(isSrdClass("Иллюзионист"))
        assertFalse(isSrdClass(""))
    }

    @Test
    fun `a class typed in a new language is the same srd class`() {
        assertEquals(srdClassNamed("Fighter"), srdClassNamed("Kämpfer"))
        assertEquals("Łotrzyk", srdClassNamed("Rogue")?.name(AppLanguage.POLISH))
        assertEquals("Explorador", srdClassesMatching("explor", AppLanguage.SPANISH).single().name(AppLanguage.SPANISH))
        assertEquals("Caminho do Furioso", srdClassNamed("Bárbaro")?.subclassNames(AppLanguage.PORTUGUESE)?.first())
    }

    @Test
    fun `the class line keeps only the filled parts`() {
        assertEquals("Паладин · Клятва преданности", classLine("Паладин", "Клятва преданности"))
        assertEquals("Паладин", classLine("Паладин", ""))
        assertEquals("Клятва преданности", classLine("", "Клятва преданности"))
        assertEquals("", classLine("", ""))
    }

    @Test
    fun `every class of the SRD has its subclass in both languages`() {
        assertTrue(SrdClasses.all.all { it.subclasses.isNotEmpty() })
        assertEquals("Круг земли", srdClassNamed("друид")?.subclassNames(AppLanguage.RUSSIAN)?.first())
        assertEquals("Champion", srdClassNamed("Fighter")?.subclassNames(AppLanguage.ENGLISH)?.first())
    }
}
