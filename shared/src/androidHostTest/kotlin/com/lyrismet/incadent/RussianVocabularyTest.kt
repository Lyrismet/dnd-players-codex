package com.lyrismet.incadent

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// the project vocabulary from CLAUDE.md, касание stays allowed as the spell range
class RussianVocabularyTest {
    private val forbidden =
        mapOf(
            "тап" to "нажмите",
            "коснит" to "нажмите",
            "кликн" to "нажмите",
            "локаци" to "место",
            "парти" to "отряд",
        )

    private fun stringsOf(text: String): Map<String, String> =
        Regex("""<(string|plurals|string-array) name="([^"]+)"[^>]*>(.*?)</\1>""", RegexOption.DOT_MATCHES_ALL)
            .findAll(text)
            .associate { it.groupValues[2] to it.groupValues[3] }

    @Test
    fun `russian strings use the project words`() {
        val strings = stringsOf(File("src/commonMain/composeResources/values/strings.xml").readText())
        val found =
            forbidden.flatMap { (stem, instead) ->
                val word = Regex("""(?<![а-яё])$stem[а-яё]*""", RegexOption.IGNORE_CASE)
                strings.mapNotNull { (key, text) ->
                    word.find(text)?.let { "$key: ${it.value}, use $instead" }
                }
            }
        assertEquals(emptyList(), found)
    }
}
