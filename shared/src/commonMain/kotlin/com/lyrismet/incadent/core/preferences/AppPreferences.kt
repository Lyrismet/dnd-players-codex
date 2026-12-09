package com.lyrismet.incadent.core.preferences

enum class SessionNumbering(
    val tag: String,
) {
    ROMAN("roman"),
    ARABIC("arabic"),
}

enum class MentionStyle(
    val tag: String,
) {
    FILLED("filled"),
    UNDERLINE("underline"),
}

/** whether the "hold a field to edit it" hint still has to be shown in a codex card */
enum class HoldHintState(
    val tag: String,
) {
    PENDING("pending"),
    SEEN("seen"),
}

/** whether a list's one-time swipe-gesture peek still has to be shown - sessions and codex each track their own */
enum class SwipeHintState(
    val tag: String,
) {
    PENDING("pending"),
    SEEN("seen"),
}

/** the colour that stands in for gold in buttons, selection, overlines and ornaments */
enum class AccentColor(
    val tag: String,
) {
    GOLD("gold"),
    SILVER("silver"),
    AMETHYST("amethyst"),
    TURQUOISE("turquoise"),
}

/** the one colour of magic - spell slots, cantrips and spell labels across the app */
enum class MagicColor(
    val tag: String,
) {
    ARCANA("arcana"),
    RUBY("ruby"),
    FROST("frost"),
    GOLD("gold"),
    SILVER("silver"),
}
