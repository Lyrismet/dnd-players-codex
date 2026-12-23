package com.lyrismet.incadent.feature.codex.presentation.party

import com.lyrismet.incadent.core.preferences.AppPreferencesRepository
import com.lyrismet.incadent.feature.codex.domain.model.PartyMember
import com.lyrismet.incadent.feature.codex.domain.repository.PartyRepository
import com.lyrismet.incadent.feature.codex.domain.repository.quickPartyMember
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** marks one character of the party as the player's own, the banner and the "me" screen both use it */
@Inject
@SingleIn(AppScope::class)
class PlayerCharacterPicker(
    private val partyRepository: PartyRepository,
    private val preferences: AppPreferencesRepository,
) {
    private val fill = MutableStateFlow<Long?>(null)

    /** the character just made here, the "me" screen opens its sheet to be filled in once it shows it */
    val pendingFill: StateFlow<Long?> = fill.asStateFlow()

    fun pick(
        scope: CoroutineScope,
        party: List<PartyMember>,
        id: Long,
    ) {
        val chosen = party.find { it.id == id } ?: return
        scope.launch { partyRepository.upsert(chosen.copy(isPlayerCharacter = true)) }
    }

    /** a new character that is the player's own from the start, named and filled in on the "me" screen */
    fun create(
        scope: CoroutineScope,
        name: String,
    ) {
        scope.launch { fill.value = partyRepository.upsert(quickPartyMember(name).copy(isPlayerCharacter = true)) }
    }

    fun fillOpened() {
        fill.value = null
    }

    fun hideBanner(campaignId: String?) {
        if (campaignId != null) preferences.setMeBannerHidden(campaignId, true)
    }
}
