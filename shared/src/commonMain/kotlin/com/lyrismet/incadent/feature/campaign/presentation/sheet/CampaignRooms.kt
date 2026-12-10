package com.lyrismet.incadent.feature.campaign.presentation.sheet

import com.lyrismet.incadent.feature.campaign.domain.model.Campaign
import com.lyrismet.incadent.feature.campaign.presentation.account.AccountState
import com.lyrismet.incadent.feature.campaign.presentation.room.RoomEvent

// the room events that open a room sheet in place of the campaign one
internal val RoomOpeners = setOf(RoomEvent.CreateClicked, RoomEvent.JoinClicked)

internal fun playTogetherOf(account: AccountState): PlayTogether =
    when (account) {
        AccountState.Hidden -> PlayTogether.HIDDEN
        AccountState.SignedOut -> PlayTogether.JOIN
        is AccountState.SignedIn -> if (account.canCreateRooms) PlayTogether.CREATE_AND_JOIN else PlayTogether.JOIN
    }

// a room is copied from a campaign of this device, never from another room
internal fun roomSourcesOf(
    campaigns: List<Campaign>,
    sessionWords: Map<String, String>,
    suffixes: Map<String, String>,
): List<CampaignSourceItem> =
    campaigns
        .filter { it.room == null }
        .map { CampaignSourceItem(it.id, it.name, sessionWords.getValue(it.id) + suffixes.getValue(it.id)) }
