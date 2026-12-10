package com.lyrismet.incadent.feature.campaign.domain.room

import kotlin.random.Random

/** the room code alphabet, 0/O and 1/I are left out so a code read aloud is never misheard */
const val ROOM_CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
const val ROOM_CODE_LENGTH = 6

/** a code lives seven days from its creation */
const val ROOM_CODE_LIFETIME_MILLIS = 7L * 24 * 60 * 60 * 1000

fun newRoomCode(random: Random = Random): String =
    (1..ROOM_CODE_LENGTH).map { ROOM_CODE_ALPHABET[random.nextInt(ROOM_CODE_ALPHABET.length)] }.joinToString("")

/** what a typed or pasted text gives as a code - upper case, only the alphabet, at most six characters */
fun normalizeRoomCode(text: String): String =
    text
        .uppercase()
        .filter { it in ROOM_CODE_ALPHABET }
        .take(ROOM_CODE_LENGTH)

/** a pasted text that holds exactly one whole code, separators and spaces aside, null for anything else */
fun roomCodeIn(text: String): String? {
    val compact = text.uppercase().filter { it.isLetterOrDigit() }
    return compact.takeIf { it.length == ROOM_CODE_LENGTH && it.all { c -> c in ROOM_CODE_ALPHABET } }
}

/** whole days left until [expiresAt], a part of a day counts as a day */
fun roomCodeDaysLeft(
    expiresAt: Long,
    now: Long,
): Int {
    val day = 24 * 60 * 60 * 1000L
    return ((expiresAt - now + day - 1) / day).toInt().coerceAtLeast(0)
}
