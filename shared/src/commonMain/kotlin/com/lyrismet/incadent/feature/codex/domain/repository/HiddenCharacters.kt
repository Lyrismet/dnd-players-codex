package com.lyrismet.incadent.feature.codex.domain.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** the party records whose players keep them to themselves, the player's name by record key */
interface HiddenCharacters {
    fun observeHidden(): Flow<Map<String, String>>

    object None : HiddenCharacters {
        override fun observeHidden(): Flow<Map<String, String>> = flowOf(emptyMap())
    }
}
