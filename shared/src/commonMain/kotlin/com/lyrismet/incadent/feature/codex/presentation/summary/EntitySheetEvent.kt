package com.lyrismet.incadent.feature.codex.presentation.summary

import com.lyrismet.incadent.feature.codex.domain.model.DamageState
import com.lyrismet.incadent.feature.codex.domain.model.DamageType
import com.lyrismet.incadent.feature.codex.domain.model.NpcLifeState
import com.lyrismet.incadent.feature.codex.domain.model.NpcStatus
import com.lyrismet.incadent.feature.codex.domain.model.PartyPresence
import com.lyrismet.incadent.feature.codex.domain.model.QuestStatus
import kotlinx.coroutines.CoroutineScope

/** everything an entity card can ask its host for - each screen wraps it in one event of its own */
sealed interface EntitySheetEvent {
    data class EntityClicked(
        val ref: EntityRef,
    ) : EntitySheetEvent

    data class NpcStatusSelected(
        val npcId: Long,
        val status: NpcStatus,
    ) : EntitySheetEvent

    data class NpcLifeSelected(
        val npcId: Long,
        val lifeState: NpcLifeState,
    ) : EntitySheetEvent

    data class PartyPresenceSelected(
        val partyId: Long,
        val presence: PartyPresence,
    ) : EntitySheetEvent

    data class PartyRevived(
        val partyId: Long,
    ) : EntitySheetEvent

    /** the arrow in the level field of the player's own character */
    data class PartyLevelRaised(
        val partyId: Long,
    ) : EntitySheetEvent

    data class QuestStatusSelected(
        val questId: Long,
        val status: QuestStatus,
    ) : EntitySheetEvent

    data class SpeciesVulnerabilityChanged(
        val speciesId: Long,
        val type: DamageType,
        val state: DamageState?,
    ) : EntitySheetEvent

    data class SpeciesFactsChanged(
        val speciesId: Long,
        val facts: List<String>,
    ) : EntitySheetEvent

    data class NpcFactsChanged(
        val npcId: Long,
        val facts: List<String>,
    ) : EntitySheetEvent

    data class NpcVulnerabilityChanged(
        val npcId: Long,
        val type: DamageType,
        val state: DamageState?,
    ) : EntitySheetEvent

    data class NpcVulnerabilitiesEdited(
        val npcId: Long,
        val before: Map<DamageType, DamageState>,
    ) : EntitySheetEvent

    data class PartyVulnerabilityChanged(
        val partyId: Long,
        val type: DamageType,
        val state: DamageState?,
    ) : EntitySheetEvent

    data class PartyVulnerabilitiesEdited(
        val partyId: Long,
        val before: Map<DamageType, DamageState>,
    ) : EntitySheetEvent

    /** the card's "в этой заметке" row stepped the count of the tapped chip - only a session screen can act on it */
    data class SpeciesNoteQuantityStepped(
        val delta: Int,
    ) : EntitySheetEvent

    data class ItemQuantityStepped(
        val itemId: Long,
        val delta: Int,
    ) : EntitySheetEvent

    data class GearHeld(
        val ref: EntityRef,
    ) : EntitySheetEvent

    data class RelatedNoteClicked(
        val sessionNoteId: Long,
        val entryId: Long,
    ) : EntitySheetEvent

    data class LinkOfferApplied(
        val offer: LinkOffer,
    ) : EntitySheetEvent

    data class LinkOfferDismissed(
        val offer: LinkOffer,
    ) : EntitySheetEvent

    /** "Вернуть прежнюю версию" in the sheet of the last edit of a record */
    data class LastEditReverted(
        val ref: EntityRef,
    ) : EntitySheetEvent

    data object Dismissed : EntitySheetEvent
}

/** true for the events that write a record - an archived campaign drops these */
fun EntitySheetEvent.writesCampaignData(): Boolean =
    when (this) {
        is EntitySheetEvent.NpcStatusSelected,
        is EntitySheetEvent.NpcLifeSelected,
        is EntitySheetEvent.PartyPresenceSelected,
        is EntitySheetEvent.PartyRevived,
        is EntitySheetEvent.PartyLevelRaised,
        is EntitySheetEvent.QuestStatusSelected,
        is EntitySheetEvent.SpeciesVulnerabilityChanged,
        is EntitySheetEvent.NpcVulnerabilityChanged,
        is EntitySheetEvent.SpeciesFactsChanged,
        is EntitySheetEvent.NpcFactsChanged,
        is EntitySheetEvent.NpcVulnerabilitiesEdited,
        is EntitySheetEvent.PartyVulnerabilityChanged,
        is EntitySheetEvent.PartyVulnerabilitiesEdited,
        is EntitySheetEvent.SpeciesNoteQuantityStepped,
        is EntitySheetEvent.ItemQuantityStepped,
        is EntitySheetEvent.GearHeld,
        is EntitySheetEvent.LinkOfferApplied,
        is EntitySheetEvent.LinkOfferDismissed,
        is EntitySheetEvent.LastEditReverted,
        -> true
        is EntitySheetEvent.EntityClicked,
        is EntitySheetEvent.RelatedNoteClicked,
        EntitySheetEvent.Dismissed,
        -> false
    }

/** runs one card event against the open sheet, a flat dispatch table with one branch per event variant */
@Suppress("CyclomaticComplexMethod")
fun EntitySheetInteractions.onEvent(
    scope: CoroutineScope,
    event: EntitySheetEvent,
) {
    when (event) {
        is EntitySheetEvent.EntityClicked -> onEntityClicked(event.ref)
        is EntitySheetEvent.NpcStatusSelected -> onNpcStatusSelected(scope, event.npcId, event.status)
        is EntitySheetEvent.NpcLifeSelected -> onNpcLifeSelected(scope, event.npcId, event.lifeState)
        is EntitySheetEvent.PartyPresenceSelected -> onPartyPresenceSelected(scope, event.partyId, event.presence)
        is EntitySheetEvent.PartyRevived -> onPartyRevived(scope, event.partyId)
        is EntitySheetEvent.PartyLevelRaised -> onPartyLevelRaised(scope, event.partyId)
        is EntitySheetEvent.QuestStatusSelected -> onQuestStatusSelected(scope, event.questId, event.status)
        // the session screen takes this one before it gets here, a card opened elsewhere has no note to count in
        is EntitySheetEvent.SpeciesNoteQuantityStepped -> Unit
        is EntitySheetEvent.SpeciesVulnerabilityChanged ->
            onSpeciesVulnerabilityChanged(
                scope,
                event.speciesId,
                event.type,
                event.state,
            )
        is EntitySheetEvent.NpcVulnerabilityChanged ->
            onNpcVulnerabilityChanged(scope, event.npcId, event.type, event.state)
        is EntitySheetEvent.SpeciesFactsChanged -> onSpeciesFactsChanged(scope, event.speciesId, event.facts)
        is EntitySheetEvent.NpcFactsChanged -> onNpcFactsChanged(scope, event.npcId, event.facts)
        is EntitySheetEvent.NpcVulnerabilitiesEdited ->
            onNpcVulnerabilitiesEdited(scope, event.npcId, event.before)
        is EntitySheetEvent.PartyVulnerabilityChanged ->
            onPartyVulnerabilityChanged(scope, event.partyId, event.type, event.state)
        is EntitySheetEvent.PartyVulnerabilitiesEdited ->
            onPartyVulnerabilitiesEdited(scope, event.partyId, event.before)
        // the codex screen takes these two before they get here, no other host has an item stack or a gear pick
        is EntitySheetEvent.ItemQuantityStepped,
        is EntitySheetEvent.GearHeld,
        -> Unit
        is EntitySheetEvent.RelatedNoteClicked -> onRelatedNoteClick(event.sessionNoteId, event.entryId)
        is EntitySheetEvent.LinkOfferApplied -> links?.apply(scope, event.offer)
        is EntitySheetEvent.LinkOfferDismissed -> links?.dismiss(scope, event.offer)
        is EntitySheetEvent.LastEditReverted -> revertLastEdit(scope, event.ref)
        EntitySheetEvent.Dismissed -> onDismissed()
    }
}

/**
 * the card's actions, every one sent to [send] as an [EntitySheetEvent]. Presence is offered only when
 * [partyPresence] is set, the rest are what only the codex manages.
 */
@Suppress("LongParameterList", "LongMethod", "CyclomaticComplexMethod")
fun entitySheetActions(
    partyPresence: Boolean = false,
    speciesVulnerabilityEdit: Boolean = false,
    npcVulnerabilityEdit: Boolean = false,
    speciesNoteEdit: Boolean = true,
    itemEdit: Boolean = false,
    onItemEditClicked: ((EntityRef) -> Unit)? = null,
    onDeleteClicked: ((EntityRef) -> Unit)? = null,
    statusesReadOnly: Boolean = false,
    quickEdit: QuickEditSheet? = null,
    // null leaves the offers off, an empty list still lets the card take the answers
    linkOffers: List<LinkOffer>? = null,
    send: (EntitySheetEvent) -> Unit,
): EntitySummarySheetActions =
    EntitySummarySheetActions(
        onEntityRefClick = { send(EntitySheetEvent.EntityClicked(it)) },
        onLastEditReverted = if (quickEdit != null) ({ send(EntitySheetEvent.LastEditReverted(it)) }) else null,
        onNpcStatusSelected = { id, status -> send(EntitySheetEvent.NpcStatusSelected(id, status)) },
        onNpcLifeSelected = { id, life -> send(EntitySheetEvent.NpcLifeSelected(id, life)) },
        onQuestStatusSelected = { id, status -> send(EntitySheetEvent.QuestStatusSelected(id, status)) },
        onRelatedNoteClick = { id, entryId -> send(EntitySheetEvent.RelatedNoteClicked(id, entryId)) },
        onDeleteClicked = onDeleteClicked,
        onPartyPresenceSelected =
            if (partyPresence) {
                { id, presence -> send(EntitySheetEvent.PartyPresenceSelected(id, presence)) }
            } else {
                null
            },
        onPartyRevived =
            if (partyPresence) {
                { id -> send(EntitySheetEvent.PartyRevived(id)) }
            } else {
                null
            },
        onPartyLevelRaised =
            if (partyPresence) {
                { id -> send(EntitySheetEvent.PartyLevelRaised(id)) }
            } else {
                null
            },
        onSpeciesVulnerabilityChanged =
            if (speciesVulnerabilityEdit) {
                { id, type, state -> send(EntitySheetEvent.SpeciesVulnerabilityChanged(id, type, state)) }
            } else {
                null
            },
        onSpeciesFactsChanged =
            if (speciesVulnerabilityEdit) {
                { id, facts -> send(EntitySheetEvent.SpeciesFactsChanged(id, facts)) }
            } else {
                null
            },
        onNpcVulnerabilityChanged =
            if (npcVulnerabilityEdit) {
                { id, type, state -> send(EntitySheetEvent.NpcVulnerabilityChanged(id, type, state)) }
            } else {
                null
            },
        onNpcFactsChanged =
            if (npcVulnerabilityEdit) {
                { id, facts -> send(EntitySheetEvent.NpcFactsChanged(id, facts)) }
            } else {
                null
            },
        onNpcVulnerabilitiesEdited =
            if (npcVulnerabilityEdit) {
                { id, before -> send(EntitySheetEvent.NpcVulnerabilitiesEdited(id, before)) }
            } else {
                null
            },
        onPartyVulnerabilityChanged =
            if (partyPresence) {
                { id, type, state -> send(EntitySheetEvent.PartyVulnerabilityChanged(id, type, state)) }
            } else {
                null
            },
        onPartyVulnerabilitiesEdited =
            if (partyPresence) {
                { id, before -> send(EntitySheetEvent.PartyVulnerabilitiesEdited(id, before)) }
            } else {
                null
            },
        onSpeciesNoteQuantityStep =
            if (speciesNoteEdit) {
                (
                    {
                        send(
                            EntitySheetEvent.SpeciesNoteQuantityStepped(it),
                        )
                    }
                )
            } else {
                null
            },
        onItemQuantityStep =
            if (itemEdit) {
                (
                    {
                        id,
                        delta,
                        ->
                        send(EntitySheetEvent.ItemQuantityStepped(id, delta))
                    }
                )
            } else {
                null
            },
        onItemEditClicked = if (itemEdit) onItemEditClicked else null,
        onGearHeld = if (itemEdit) ({ ref -> send(EntitySheetEvent.GearHeld(ref)) }) else null,
        statusesReadOnly = statusesReadOnly,
        quickEdit = quickEdit,
        linkOffers = linkOffers.orEmpty(),
        onLinkApplied = linkOffers?.let { { offer -> send(EntitySheetEvent.LinkOfferApplied(offer)) } },
        onLinkDismissed = linkOffers?.let { { offer -> send(EntitySheetEvent.LinkOfferDismissed(offer)) } },
    )
