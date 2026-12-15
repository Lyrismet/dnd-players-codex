package com.lyrismet.incadent.feature.codex.domain.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** a party record another player of the room took as theirs */
data class CharacterPlayer(
    val name: String,
    // the player keeps the character to themselves
    val hidden: Boolean,
)

/** the players of the room's party records by record key, others' only */
interface CharacterPlayers {
    fun observePlayers(): Flow<Map<String, CharacterPlayer>>

    object None : CharacterPlayers {
        override fun observePlayers(): Flow<Map<String, CharacterPlayer>> = flowOf(emptyMap())
    }
}
