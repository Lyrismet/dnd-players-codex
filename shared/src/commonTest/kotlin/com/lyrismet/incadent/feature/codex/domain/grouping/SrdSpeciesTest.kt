package com.lyrismet.incadent.feature.codex.domain.grouping

import com.lyrismet.incadent.core.preferences.AppLanguage
import com.lyrismet.incadent.feature.codex.domain.model.CreatureType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SrdSpeciesTest {
    @Test
    fun `an empty query offers nothing`() {
        assertTrue(srdSuggestions("  ", AppLanguage.RUSSIAN).isEmpty())
    }

    @Test
    fun `a prefix match comes before a match inside the name`() {
        val names = srdSuggestions("гоб", AppLanguage.RUSSIAN).map { it.names.ru }
        assertEquals(listOf("Гоблин", "Хобгоблин"), names)
    }

    @Test
    fun `the english names are searched in english`() {
        assertEquals(CreatureType.HUMANOID, srdSuggestions("gobl", AppLanguage.ENGLISH).first().type)
        assertTrue(srdSuggestions("гоб", AppLanguage.ENGLISH).isEmpty())
    }

    @Test
    fun `yo and ye are the same letter`() {
        assertEquals("Орёл", srdSuggestions("оре", AppLanguage.RUSSIAN).first().names.ru)
    }

    @Test
    fun `a name typed in full is not offered again`() {
        assertTrue(srdSuggestions("Гоблин", AppLanguage.RUSSIAN).none { it.names.ru == "Гоблин" })
    }

    @Test
    fun `the list stops at the limit`() {
        assertEquals(SRD_SUGGESTION_LIMIT, srdSuggestions("о", AppLanguage.RUSSIAN).size)
    }

    @Test
    fun `every name is unique in every language`() {
        AppLanguage.entries.forEach { language ->
            val names = SrdCatalog.species.map { it.name(language) }
            assertEquals(names.size, names.toSet().size, "$language")
        }
    }

    @Test
    fun `the new languages are searched in their own names`() {
        assertEquals(listOf("Eulenbär"), srdSuggestions("eulen", AppLanguage.GERMAN).map { it.names.de })
        assertEquals("Wilk", srdSuggestions("wil", AppLanguage.POLISH).first().names.pl)
        assertTrue(srdNotAdded(listOf("Esqueleto")).none { it.second.names.en == "Skeleton" })
    }

    @Test
    fun `an added species hides its srd twin in either language`() {
        val ru = srdNotAdded(listOf("гоблин")).map { it.second.names.ru }
        val en = srdNotAdded(listOf("Goblin")).map { it.second.names.en }
        assertFalse("Гоблин" in ru)
        assertFalse("Goblin" in en)
        assertTrue(srdNotAdded(emptyList()).all { it.first < 0 })
    }
}
