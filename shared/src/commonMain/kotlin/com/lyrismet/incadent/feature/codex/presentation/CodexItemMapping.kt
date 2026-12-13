package com.lyrismet.incadent.feature.codex.presentation

import com.lyrismet.incadent.core.format.EMPTY_VALUE_DASH
import com.lyrismet.incadent.core.format.orDash
import com.lyrismet.incadent.feature.codex.domain.model.Location
import com.lyrismet.incadent.feature.codex.domain.model.Npc
import com.lyrismet.incadent.feature.codex.domain.model.NpcLifeState
import com.lyrismet.incadent.feature.codex.domain.model.NpcStatus
import com.lyrismet.incadent.feature.codex.domain.model.PartyMember
import com.lyrismet.incadent.feature.codex.domain.model.Quest
import com.lyrismet.incadent.feature.codex.domain.model.QuestStatus
import com.lyrismet.incadent.feature.codex.presentation.style.PartyMemberColor
import com.lyrismet.incadent.feature.codex.presentation.style.toStatusColor

// the grouping's subtitle wins over the default race line when it is set
internal fun Npc.toCodexItem(
    statusLabels: Map<NpcStatus, String>,
    lifeLabels: Map<NpcLifeState, String>,
    subtitle: String? = null,
): NpcCodexItem {
    val npc = this
    val isDead = npc.lifeState == NpcLifeState.DEAD
    return NpcCodexItem(
        id = npc.id,
        name = npc.name,
        initial = npc.name.take(1).uppercase(),
        portrait = npc.portrait,
        isDead = isDead,
        lifeBadge =
            if (isDead) {
                NpcLifeBadge(lifeLabels.getValue(NpcLifeState.DEAD), NpcLifeState.DEAD.toStatusColor())
            } else {
                null
            },
        statusLabel = statusLabels.getValue(npc.status),
        statusColor = npc.status.toStatusColor(),
        subtitle = subtitle ?: npc.race,
    )
}

/** the living first, then the fallen, [fellIn] names the session each fell in */
internal fun List<PartyMember>.toPartyCodexItems(
    labels: PartyCardLabels,
    fellIn: Map<Long, String> = emptyMap(),
): List<PartyCodexItem> =
    sortedBy { it.fallen }.map { member ->
        if (member.hiddenPlayer != null) return@map member.toHiddenCodexItem(member.hiddenPlayer, labels)
        PartyCodexItem(
            id = member.id,
            name = member.name,
            initial = member.name.take(1).uppercase(),
            portrait = member.portrait,
            color = PartyMemberColor,
            presenceLabel = if (member.fallen) labels.fallen else labels.presence.getValue(member.presence),
            presenceColor = if (member.fallen) NpcLifeState.DEAD.toStatusColor() else member.presence.toStatusColor(),
            subtitle = member.ownerLine(labels),
            meta =
                if (member.fallen) {
                    listOfNotNull(labels.fallen, fellIn[member.id]).joinToString(" · ")
                } else {
                    "${labels.hpShort} ${member.hpLine()}"
                },
            fallen = member.fallen,
            viewOnly = member.isPlayerCharacter,
        )
    }

// a character kept from the party shows its player and nothing of the sheet
private fun PartyMember.toHiddenCodexItem(
    player: String,
    labels: PartyCardLabels,
) = PartyCodexItem(
    id = id,
    name = player,
    initial = player.take(1).uppercase(),
    portrait = null,
    color = PartyMemberColor,
    presenceLabel = labels.presence.getValue(presence),
    presenceColor = presence.toStatusColor(),
    subtitle = "",
    meta = labels.hidden,
    fallen = false,
    viewOnly = true,
)

// an unset max shows a dash alone, an unset current falls back to the max
private fun PartyMember.hpLine(): String =
    when {
        hpMax == null -> EMPTY_VALUE_DASH
        else -> "${hpCurrent ?: hpMax}/${hpMax.orDash(hpMaxApprox)}"
    }

private fun PartyMember.ownerLine(labels: PartyCardLabels): String =
    when {
        isPlayerCharacter -> labels.you
        playerName.isBlank() -> ""
        else -> "${labels.playerPrefix} $playerName"
    }

internal fun Quest.toCodexItem(
    npcsById: Map<Long, Npc>,
    statusLabels: Map<QuestStatus, String>,
): QuestCodexItem {
    val giverNpc = npcsById[givenByNpcId]
    return QuestCodexItem(
        id = id,
        title = title,
        statusLabel = statusLabels.getValue(status),
        statusColor = status.toStatusColor(),
        giver =
            giverNpc?.let {
                QuestGiverItem(
                    npcId = it.id,
                    name = it.name,
                    isDead = it.lifeState == NpcLifeState.DEAD,
                    color = it.status.toStatusColor(),
                )
            },
        reward = reward,
    )
}

internal fun Location.toCodexItem(subtitle: String? = null): LocationCodexItem =
    LocationCodexItem(id = id, name = name, subtitle = subtitle, cover = cover, isTopLevel = parentId == null)
