package com.lyrismet.incadent.feature.codex.domain.grouping

import com.lyrismet.incadent.core.preferences.AppLanguage

/** one name of the SRD 5.1 in every app language */
data class SrdName(
    val ru: String,
    val en: String,
    val es: String,
    val pt: String,
    val de: String,
    val pl: String,
) {
    val all: List<String> get() = listOf(ru, en, es, pt, de, pl)

    fun of(language: AppLanguage): String =
        when (language) {
            AppLanguage.RUSSIAN -> ru
            AppLanguage.ENGLISH -> en
            AppLanguage.SPANISH -> es
            AppLanguage.PORTUGUESE -> pt
            AppLanguage.GERMAN -> de
            AppLanguage.POLISH -> pl
        }
}
