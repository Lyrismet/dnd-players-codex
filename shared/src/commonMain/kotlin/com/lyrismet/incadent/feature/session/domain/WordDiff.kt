package com.lyrismet.incadent.feature.session.domain

/** a run of words of a text, [changed] when the other version does not have it */
data class DiffPart(
    val text: String,
    val changed: Boolean,
)

/** both versions of an edit split into runs, the changed runs are what was removed from [old] and added to [new] */
data class WordDiff(
    val old: List<DiffPart>,
    val new: List<DiffPart>,
)

/** compares word by word, a note is a few lines so the quadratic table is small */
fun wordDiff(
    old: String,
    new: String,
): WordDiff {
    val a = old.splitWords()
    val b = new.splitWords()
    val common = Array(a.size + 1) { IntArray(b.size + 1) }
    for (i in a.indices.reversed()) {
        for (j in b.indices.reversed()) {
            common[i][j] = if (a[i] == b[j]) common[i + 1][j + 1] + 1 else maxOf(common[i + 1][j], common[i][j + 1])
        }
    }
    val keptOld = BooleanArray(a.size)
    val keptNew = BooleanArray(b.size)
    var i = 0
    var j = 0
    while (i < a.size && j < b.size) {
        when {
            a[i] == b[j] -> {
                keptOld[i++] = true
                keptNew[j++] = true
            }
            common[i + 1][j] >= common[i][j + 1] -> i++
            else -> j++
        }
    }
    return WordDiff(a.toParts(keptOld), b.toParts(keptNew))
}

private fun String.splitWords(): List<String> = split(Regex("(?<=\\s)|(?=\\s)")).filter { it.isNotEmpty() }

// whitespace never counts as a change on its own, it joins the run next to it
private fun List<String>.toParts(kept: BooleanArray): List<DiffPart> {
    val parts = mutableListOf<DiffPart>()
    forEachIndexed { index, word ->
        val changed = !kept[index] && word.isNotBlank()
        val last = parts.lastOrNull()
        if (last != null && (word.isBlank() || last.changed == changed)) {
            parts[parts.lastIndex] = last.copy(text = last.text + word)
        } else {
            parts += DiffPart(word, changed)
        }
    }
    return parts
}
