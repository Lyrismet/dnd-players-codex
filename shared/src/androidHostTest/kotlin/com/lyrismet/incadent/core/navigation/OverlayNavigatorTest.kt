package com.lyrismet.incadent.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.lyrismet.incadent.feature.campaign.presentation.exchange.ImportScreen
import com.lyrismet.incadent.feature.campaign.presentation.room.RoomReturnScreen
import com.lyrismet.incadent.testing.awaitUntil
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.test.test
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class OverlayNavigatorTest {
    private data class Shown(
        val campaignId: String?,
        val overlay: OverlayNavigator,
    ) : CircuitUiState

    private val campaign = MutableStateFlow<String?>("old")
    private val root =
        object : Presenter<Shown> {
            @Composable
            override fun present(): Shown {
                val id by campaign.collectAsState()
                return Shown(id, rememberOverlayNavigator(id) { it is RoomReturnScreen && it.campaignId == id })
            }
        }

    @Test
    fun `a campaign switch keeps the return sheet of the campaign it opens and closes the rest`() =
        runTest {
            val back = RoomReturnScreen("room", "Пепел", "mira", "Аня")
            root.test {
                awaitUntil { it.campaignId == "old" }.overlay.run {
                    goTo(back)
                    goTo(ImportScreen)
                }
                campaign.value = "room"
                assertEquals(back, awaitUntil { it.campaignId == "room" }.overlay.top)
                campaign.value = "old"
                assertEquals(null, awaitUntil { it.campaignId == "old" }.overlay.top)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
