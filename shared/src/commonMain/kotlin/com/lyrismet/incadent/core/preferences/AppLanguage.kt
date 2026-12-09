package com.lyrismet.incadent.core.preferences

enum class AppLanguage(
    val tag: String,
    val decimalSeparator: Char = ',',
) {
    RUSSIAN("ru"),
    ENGLISH("en", decimalSeparator = '.'),
    SPANISH("es"),
    PORTUGUESE("pt"),
    GERMAN("de"),
    POLISH("pl"),
}
