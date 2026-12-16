package com.lyrismet.incadent.feature.campaign.domain

import com.lyrismet.incadent.feature.campaign.domain.model.CampaignRoom
import com.lyrismet.incadent.feature.campaign.domain.model.copyDaysLeft
import kotlin.test.Test
import kotlin.test.assertEquals

class RoomCopyDaysTest {
    private val day = 24 * 60 * 60 * 1000L
    private val gone = CampaignRoom("r", false, goneAt = 1_000L)

    @Test
    fun `a fresh copy has all fourteen days`() = assertEquals(14, gone.copyDaysLeft(1_000L))

    @Test
    fun `a started day still counts as one`() = assertEquals(1, gone.copyDaysLeft(1_000L + 13 * day + 1))

    @Test
    fun `a run out copy has no days and a live room has none either`() {
        assertEquals(0, gone.copyDaysLeft(1_000L + 20 * day))
        assertEquals(0, CampaignRoom("r", false).copyDaysLeft(0))
    }
}
