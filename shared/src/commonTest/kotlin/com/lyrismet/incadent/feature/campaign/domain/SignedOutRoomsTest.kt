package com.lyrismet.incadent.feature.campaign.domain

import com.lyrismet.incadent.feature.campaign.domain.model.Campaign
import com.lyrismet.incadent.feature.campaign.domain.model.CampaignRoom
import com.lyrismet.incadent.feature.campaign.domain.model.CampaignStatus
import com.lyrismet.incadent.feature.campaign.domain.model.CampaignTransfer
import com.lyrismet.incadent.feature.campaign.domain.model.TransferCandidates
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SignedOutRoomsTest {
    private fun campaign(
        id: String,
        room: Boolean,
    ) = Campaign(id, id, CampaignStatus.LIVE, 0, null, null, if (room) CampaignRoom("r$id", false) else null)

    @Test
    fun `the room campaigns leave and the own ones stay`() =
        runTest {
            val repo = Campaigns(listOf(campaign("own", room = false), campaign("shared", room = true)))
            repo.dropRoomCampaigns()
            assertEquals(listOf("own"), repo.all.value.map { it.id })
        }

    private class Campaigns(
        start: List<Campaign>,
    ) : CampaignRepository {
        val all = MutableStateFlow(start)

        override fun observeAll(): Flow<List<Campaign>> = all

        override fun observeCurrent(): Flow<Campaign?> = emptyFlow()

        override suspend fun open(id: String) = Unit

        override suspend fun create(
            name: String,
            transfer: CampaignTransfer?,
            starterPhrases: List<String>,
        ): Int = 0

        override suspend fun rename(
            id: String,
            name: String,
        ) = Unit

        override suspend fun archive(id: String) = Unit

        override suspend fun resume(id: String) = Unit

        override suspend fun deleteWithData(id: String) {
            all.value = all.value.filter { it.id != id }
        }

        override fun observeTransferCandidates(sourceId: String): Flow<TransferCandidates> = emptyFlow()
    }
}
