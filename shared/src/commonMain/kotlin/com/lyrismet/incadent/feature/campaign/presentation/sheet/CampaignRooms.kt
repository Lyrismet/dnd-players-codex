package com.lyrismet.incadent.feature.campaign.presentation.sheet

import androidx.compose.runtime.Composable
import com.lyrismet.incadent.feature.campaign.domain.model.Campaign
import com.lyrismet.incadent.feature.campaign.domain.model.isRoomCopy
import com.lyrismet.incadent.feature.campaign.presentation.account.AccountState
import com.lyrismet.incadent.feature.campaign.presentation.room.RoomEvent
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.campaign_player_level_format
import org.jetbrains.compose.resources.stringResource

// the room events that open a room sheet in place of the campaign one
internal val RoomOpeners = setOf(RoomEvent.CreateClicked, RoomEvent.JoinClicked)

internal fun playTogetherOf(account: AccountState): PlayTogether =
    when (account) {
        AccountState.Hidden -> PlayTogether.HIDDEN
        AccountState.SignedOut -> PlayTogether.JOIN
        is AccountState.SignedIn -> if (account.canCreateRooms) PlayTogether.CREATE_AND_JOIN else PlayTogether.JOIN
    }

// null for a campaign that is not a room, zero until its count is known
internal fun Campaign.roomMembers(counts: Map<String, Int>): Int? =
    room?.takeUnless { isRoomCopy }?.let { counts[id] ?: 0 }

/** the room marks of a card, a member's campaign takes its name from the room and is not renamed */
internal fun CampaignCardItem.withRoom(
    campaign: Campaign,
    counts: Map<String, Int>,
) = copy(roomMembers = campaign.roomMembers(counts), renamable = campaign.room?.isOwner != false)

// a room is copied from a campaign of this device, never from another room
internal fun roomSourcesOf(
    campaigns: List<Campaign>,
    sessionWords: Map<String, String>,
    suffixes: Map<String, String>,
): List<CampaignSourceItem> =
    campaigns
        .filter { it.room == null }
        .map { CampaignSourceItem(it.id, it.name, sessionWords.getValue(it.id) + suffixes.getValue(it.id)) }

// "колдунья 7 ур.", blank parts left out
@Composable
internal fun classAndLevel(
    characterClass: String,
    level: Int?,
): String {
    val levelText = level?.let { stringResource(Res.string.campaign_player_level_format, it) }
    return listOfNotNull(characterClass.lowercase().takeIf { it.isNotBlank() }, levelText).joinToString(" ")
}
