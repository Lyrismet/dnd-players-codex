package com.lyrismet.incadent.feature.campaign.data

import com.lyrismet.incadent.core.campaign.CurrentCampaign
import com.lyrismet.incadent.feature.campaign.domain.repository.RoomRepository
import com.lyrismet.incadent.feature.codex.domain.repository.CharacterPlayer
import com.lyrismet.incadent.feature.codex.domain.repository.CharacterPlayers
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart

/** the characters other players of the open campaign's room took as theirs */
@OptIn(ExperimentalCoroutinesApi::class)
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class CharacterPlayersImpl(
    private val rooms: RoomRepository,
    private val current: CurrentCampaign,
) : CharacterPlayers {
    // the last answer by campaign, a list opened again must not flash what is hidden
    private val seen = mutableMapOf<String, Map<String, CharacterPlayer>>()

    override fun observePlayers(): Flow<Map<String, CharacterPlayer>> =
        current.id
            .flatMapLatest { id ->
                if (id == null) {
                    flowOf(emptyMap())
                } else {
                    rooms
                        .observeRoom(id)
                        .map { room ->
                            room
                                ?.members
                                .orEmpty()
                                .filter { !it.isMe && !it.left && it.characterKey.isNotEmpty() }
                                .associate { it.characterKey to CharacterPlayer(it.name, it.hiddenFromMe) }
                        }.onEach { seen[id] = it }
                        // the party is listed at once, the server's word comes after it
                        .onStart { emit(seen[id].orEmpty()) }
                }
            }.distinctUntilChanged()
}
