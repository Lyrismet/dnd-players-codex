package com.lyrismet.incadent.feature.codex.presentation.summary

import com.lyrismet.incadent.core.designsystem.component.PortraitMark
import com.lyrismet.incadent.feature.codex.domain.model.PartyMember
import com.lyrismet.incadent.feature.codex.presentation.style.PartyMemberColor

/** the card of a character its player keeps from the party - the player's name and the notes, nothing of the sheet */
internal fun buildHiddenPartySummary(
    member: PartyMember,
    player: String,
    lookup: EntityLookup,
) = EntitySummaryItem.PartySummary(
    ref = EntityRef.Party(member.id),
    name = player,
    overlineValue = "",
    subtitle = lookup.partyHiddenLabel,
    description = "",
    emblem =
        EntityEmblem(
            mark = PortraitMark.Letter(player.take(1).uppercase()),
            shape = EntityEmblemShape.CIRCLE,
            color = PartyMemberColor,
        ),
    presenceOptions = emptyList(),
    facts = emptyList(),
    relatedNotes = buildRelatedNotes(EntityRef.Party(member.id), lookup),
    viewOnly = true,
    hidden = true,
)
