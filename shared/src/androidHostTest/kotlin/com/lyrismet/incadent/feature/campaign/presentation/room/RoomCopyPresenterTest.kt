package com.lyrismet.incadent.feature.campaign.presentation.room

import com.lyrismet.incadent.core.navigation.OverlayNavigator
import com.lyrismet.incadent.feature.campaign.domain.model.Campaign
import com.lyrismet.incadent.feature.campaign.domain.model.CampaignRoom
import com.lyrismet.incadent.feature.campaign.domain.model.CampaignStatus
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.campaign.presentation.exchange.ExportScreen
import com.lyrismet.incadent.feature.settings.presentation.NoCampaigns
import com.lyrismet.incadent.testing.awaitUntil
import com.lyrismet.incadent.testing.withAndroidLocals
import com.slack.circuit.test.test
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
@RunWith(RobolectricTestRunner::class)
class RoomCopyPresenterTest {
    private val overlay = OverlayNavigator()
    private val live = Campaign("c1", "Пепел", CampaignStatus.LIVE, 0, null, null, CampaignRoom("r1", false))
    private val current = MutableStateFlow<Campaign?>(live)
    private val campaigns =
        object : CampaignRepository by NoCampaigns {
            override fun observeCurrent(): Flow<Campaign?> = current
        }

    @Test
    fun `only an answered copy of a deleted room shows the notice`() =
        runTest {
            RoomCopyPresenter(campaigns).withAndroidLocals(overlay).test {
                assertNull(awaitItem().daysLeft)
                val gone = live.copy(room = CampaignRoom("r1", false, Clock.System.now().toEpochMilliseconds()))
                current.value = gone
                current.value = gone.copy(status = CampaignStatus.ARCHIVED)
                val shown = awaitUntil { it.daysLeft != null }
                assertEquals(14, shown.daysLeft)
                shown.eventSink(RoomCopyEvent.ExportClicked)
                assertEquals(ExportScreen("c1"), overlay.top)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
