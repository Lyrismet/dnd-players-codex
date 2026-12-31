package com.lyrismet.incadent

import com.lyrismet.incadent.core.preferences.AppLanguage
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// the resource folder of an app language, russian is the default one
internal fun stringFolder(language: AppLanguage) =
    if (language == AppLanguage.RUSSIAN) "values" else "values-${language.tag}"

internal val STRING_FOLDERS = AppLanguage.entries.map(::stringFolder)

class StringResourcesTest {
    private fun textOf(folder: String) = File("src/commonMain/composeResources/$folder/strings.xml").readText()

    private fun keysOf(folder: String): Set<String> =
        Regex("""<(?:string|plurals|string-array) name="([^"]+)"""")
            .findAll(textOf(folder))
            .map { it.groupValues[1] }
            .toSet()

    private fun slotsIn(text: String) = Regex("""%\d\$[sd]|\{\w+\}""").findAll(text).map { it.value }.toSet()

    // every format slot of a key with the items of plurals and arrays merged
    private fun slotsOf(folder: String): Map<String, Set<String>> =
        Regex("""<(string|plurals|string-array) name="([^"]+)"[^>]*>(.*?)</\1>""", RegexOption.DOT_MATCHES_ALL)
            .findAll(textOf(folder))
            .associate { it.groupValues[2] to slotsIn(it.groupValues[3]) }

    // every item of plurals and arrays as key, quantity (empty for an array) and its own slots
    private fun itemsOf(folder: String): List<Triple<String, String, Set<String>>> =
        Regex("""<(plurals|string-array) name="([^"]+)"[^>]*>(.*?)</\1>""", RegexOption.DOT_MATCHES_ALL)
            .findAll(textOf(folder))
            .flatMap { block ->
                Regex("""<item(?: quantity="(\w+)")?>(.*?)</item>""", RegexOption.DOT_MATCHES_ALL)
                    .findAll(block.groupValues[3])
                    .map { Triple(block.groupValues[2], it.groupValues[1], slotsIn(it.groupValues[2])) }
            }.toList()

    @Test
    fun `every language has the same keys as russian`() {
        val russian = keysOf("values")
        STRING_FOLDERS.drop(1).forEach { folder ->
            val other = keysOf(folder)
            assertEquals(emptySet(), russian - other, "keys missing in $folder")
            assertEquals(emptySet(), other - russian, "keys missing in values")
        }
    }

    @Test
    fun `every language keeps the format slots of english`() {
        val english = slotsOf("values-en")
        STRING_FOLDERS.filter { it != "values-en" && it != "values" }.forEach { folder ->
            val mismatched = slotsOf(folder).filter { (key, slots) -> slots != english[key] }.keys
            assertEquals(emptySet(), mismatched, "slots differ from values-en in $folder")
        }
    }

    // only the one form may drop the number, so two to four sessions in polish still show their count
    @Test
    fun `every plural form and array item keeps the slots of its key`() {
        val english = slotsOf("values-en")
        STRING_FOLDERS.filter { it != "values-en" && it != "values" }.forEach { folder ->
            val broken =
                itemsOf(folder).filter { (key, quantity, slots) ->
                    val all = english.getValue(key)
                    if (quantity == "one") !all.containsAll(slots) else slots != all
                }
            assertEquals(emptyList(), broken, "plural or array items lose slots in $folder")
        }
    }

    // a line break inside a value shows up in the app as a gap and an indent
    @Test
    fun `no string wraps its text across lines`() {
        val broken =
            STRING_FOLDERS.flatMap { folder ->
                Regex("""<(string|item)(?=[\s>])[^>]*>(.*?)</\1>""", RegexOption.DOT_MATCHES_ALL)
                    .findAll(textOf(folder))
                    .map { it.groupValues[2] }
                    .filter { it.contains('\n') || it != it.trim() }
                    .map { "$folder ${it.take(40)}" }
                    .toList()
            }
        assertEquals(emptyList(), broken)
    }

    // compose resources print the backslash of an android style escaped apostrophe
    @Test
    fun `no string escapes an apostrophe`() {
        assertEquals(emptyList(), STRING_FOLDERS.filter { "\\'" in textOf(it) })
    }
}
