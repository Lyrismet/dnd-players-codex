package com.lyrismet.incadent.feature.campaign.domain

import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import kotlinx.coroutines.flow.first

/** the rooms leave the phone together with the account, the campaigns of this device stay */
suspend fun CampaignRepository.dropRoomCampaigns() {
    observeAll().first().filter { it.room != null }.forEach { deleteWithData(it.id) }
}
