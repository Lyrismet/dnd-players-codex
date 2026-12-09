package com.lyrismet.incadent

import com.lyrismet.incadent.core.preferences.AppLanguage
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// the resource folder of every app language, russian is the default one
internal val STRING_FOLDERS =
    listOf("values") + AppLanguage.entries.filter { it != AppLanguage.RUSSIAN }.map { "values-${it.tag}" }

class StringResourcesTest {
    private val folders = STRING_FOLDERS

    private fun textOf(folder: String) = File("src/commonMain/composeResources/$folder/strings.xml").readText()

    private fun keysOf(folder: String): Set<String> =
        Regex("""<(?:string|plurals|string-array) name="([^"]+)"""")
            .findAll(textOf(folder))
            .map { it.groupValues[1] }
            .toSet()

    // every format slot of a key with the items of plurals and arrays merged, the one form may drop the number
    private fun slotsOf(folder: String): Map<String, Set<String>> =
        Regex("""<(string|plurals|string-array) name="([^"]+)"[^>]*>(.*?)</\1>""", RegexOption.DOT_MATCHES_ALL)
            .findAll(textOf(folder))
            .associate { match ->
                match.groupValues[2] to
                    Regex("""%\d\$[sd]|\{\w+\}""").findAll(match.groupValues[3]).map { it.value }.toSet()
            }

    @Test
    fun `every language has the same keys as russian`() {
        val russian = keysOf("values")
        folders.drop(1).forEach { folder ->
            val other = keysOf(folder)
            assertEquals(emptySet(), russian - other, "keys missing in $folder")
            assertEquals(emptySet(), other - russian, "keys missing in values")
        }
    }

    @Test
    fun `every language keeps the format slots of english`() {
        val english = slotsOf("values-en")
        folders.filter { it != "values-en" && it != "values" }.forEach { folder ->
            val mismatched = slotsOf(folder).filter { (key, slots) -> slots != english[key] }.keys
            assertEquals(emptySet(), mismatched, "slots differ from values-en in $folder")
        }
    }

    // a line break inside a value shows up in the app as a gap and an indent
    @Test
    fun `no string wraps its text across lines`() {
        val broken =
            folders.flatMap { folder ->
                Regex("""<(string|item)(?=[\s>])[^>]*>(.*?)</\1>""", RegexOption.DOT_MATCHES_ALL)
                    .findAll(textOf(folder))
                    .map { it.groupValues[2] }
                    .filter { it.contains('\n') || it != it.trim() }
                    .map { "$folder ${it.take(40)}" }
                    .toList()
            }
        assertEquals(emptyList(), broken)
    }
}
