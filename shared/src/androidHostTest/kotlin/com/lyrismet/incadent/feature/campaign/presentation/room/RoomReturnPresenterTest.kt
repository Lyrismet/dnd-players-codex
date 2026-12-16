package com.lyrismet.incadent.feature.campaign.presentation.room

import com.lyrismet.incadent.core.file.FileOrigin
import com.lyrismet.incadent.core.file.MemoryFile
import com.lyrismet.incadent.feature.campaign.data.remote.FakeRoomRepository
import com.lyrismet.incadent.feature.campaign.domain.model.FileCharacter
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignExchangeRepository
import com.lyrismet.incadent.feature.codex.domain.model.PartyMember
import com.lyrismet.incadent.feature.codex.domain.model.PartyPresence
import com.lyrismet.incadent.feature.codex.presentation.summary.FakePartyRepository
import com.lyrismet.incadent.feature.settings.presentation.NoExchange
import com.lyrismet.incadent.testing.awaitUntil
import com.lyrismet.incadent.testing.withAndroidLocals
import com.slack.circuit.test.FakeNavigator
import com.slack.circuit.test.test
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class RoomReturnPresenterTest {
    private val screen = RoomReturnScreen("c1", "Пепел", "mira", "Аня")
    private val navigator = FakeNavigator(screen)
    private val rooms = FakeRoomRepository()
    private val attached = mutableListOf<Long>()
    private var hero: FileCharacter? = FileCharacter("Мира", "Тифлинг", "Колдун", 7)
    private val exchange =
        object : CampaignExchangeRepository by NoExchange {
            override suspend fun readCharacter(origin: FileOrigin): FileCharacter? = hero

            override suspend fun attachCharacter(
                origin: FileOrigin,
                campaignId: String,
                memberId: Long,
            ) {
                attached += memberId
            }
        }
    private val party =
        FakePartyRepository(
            PartyMember(5, "Мира", "Колдун", "Тифлинг", 7, "", false, PartyPresence.IN, 40, 40, "", originId = "mira"),
        )
    private val file =
        object : FileOrigin {
            override val name = "Мира.incadent.json"

            override fun open() = MemoryFile()
        }

    private fun presenter() = RoomReturnPresenter(screen, rooms, party, exchange, navigator).withAndroidLocals()

    @Test
    fun `a file with the character is attached to the old card`() =
        runTest {
            presenter().test {
                val ready = awaitUntil { !it.waiting }
                assertEquals(true, ready.card.character?.startsWith("Мира · тифлинг"))
                ready.eventSink(RoomReturnEvent.FilePicked(file))
                awaitUntil { it.canAttach }.eventSink(RoomReturnEvent.AttachClicked)
                navigator.awaitPop()
                assertEquals(listOf(5L), attached)
                assertEquals(listOf("reclaim 5"), rooms.actions)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `a file without a character cannot be attached`() =
        runTest {
            hero = null
            presenter().test {
                awaitUntil { !it.waiting }.eventSink(RoomReturnEvent.FilePicked(file))
                val wrong = awaitUntil { it.failed }
                assertTrue(!wrong.canAttach)
                wrong.eventSink(RoomReturnEvent.AttachClicked)
                assertTrue(attached.isEmpty())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `without a file the card comes back bare`() =
        runTest {
            presenter().test {
                awaitUntil { !it.waiting }.eventSink(RoomReturnEvent.NoFileClicked)
                awaitUntil { it.step == ReturnStep.NoFile }.eventSink(RoomReturnEvent.BareClicked)
                navigator.awaitPop()
                assertEquals(listOf("reclaim 5"), rooms.actions)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `a new character leaves the old card to the room`() =
        runTest {
            presenter().test {
                awaitUntil { !it.waiting }.eventSink(RoomReturnEvent.NewClicked)
                val form = awaitUntil { it.step is ReturnStep.NewCharacter }
                form.eventSink(RoomReturnEvent.FormChanged(CharacterForm(name = "Ирис")))
                awaitUntil { (it.step as? ReturnStep.NewCharacter)?.form?.canSave == true }.eventSink(
                    RoomReturnEvent.NewSaved,
                )
                navigator.awaitPop()
                assertEquals(
                    "Ирис",
                    rooms.characters
                        .single()
                        .second.name,
                )
                assertTrue(rooms.actions.isEmpty())
                cancelAndIgnoreRemainingEvents()
            }
        }
}
