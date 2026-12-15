package com.lyrismet.incadent.feature.session.presentation.detail

import androidx.compose.ui.text.TextRange
import com.lyrismet.incadent.core.portrait.ImageCompressor
import com.lyrismet.incadent.core.preferences.AppPreferencesRepositoryImpl
import com.lyrismet.incadent.core.undo.UndoController
import com.lyrismet.incadent.feature.campaign.data.remote.FakeRoomRepository
import com.lyrismet.incadent.feature.campaign.domain.model.Campaign
import com.lyrismet.incadent.feature.campaign.domain.model.CampaignRoom
import com.lyrismet.incadent.feature.campaign.domain.model.CampaignStatus
import com.lyrismet.incadent.feature.campaign.domain.model.RoomDetails
import com.lyrismet.incadent.feature.campaign.domain.model.RoomInvite
import com.lyrismet.incadent.feature.campaign.domain.model.RoomParticipant
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.codex.domain.repository.CodexRepositories
import com.lyrismet.incadent.feature.codex.domain.repository.NoRecordEdits
import com.lyrismet.incadent.feature.codex.presentation.summary.FakeItemRepository
import com.lyrismet.incadent.feature.codex.presentation.summary.FakeLocationRepository
import com.lyrismet.incadent.feature.codex.presentation.summary.FakeNpcMergeRepository
import com.lyrismet.incadent.feature.codex.presentation.summary.FakeNpcRepository
import com.lyrismet.incadent.feature.codex.presentation.summary.FakePartyRepository
import com.lyrismet.incadent.feature.codex.presentation.summary.FakeQuestRepository
import com.lyrismet.incadent.feature.codex.presentation.summary.FakeSpeciesRepository
import com.lyrismet.incadent.feature.combat.domain.preparation.FakeCombatRepository
import com.lyrismet.incadent.feature.combat.domain.repository.CombatFactsSource
import com.lyrismet.incadent.feature.combat.domain.results.CombatFacts
import com.lyrismet.incadent.feature.phrases.domain.repository.PhraseSnippetRepository
import com.lyrismet.incadent.feature.session.domain.model.SessionEntry
import com.lyrismet.incadent.feature.session.domain.model.SessionNote
import com.lyrismet.incadent.feature.session.domain.repository.SessionNoteRepository
import com.lyrismet.incadent.feature.session.presentation.route.SessionDetailScreen
import com.lyrismet.incadent.feature.settings.presentation.NoCampaigns
import com.lyrismet.incadent.testing.awaitUntil
import com.lyrismet.incadent.testing.withAndroidLocals
import com.russhwolf.settings.MapSettings
import com.slack.circuit.test.FakeNavigator
import com.slack.circuit.test.test
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val NOTE_ID = 7L
private val evening = LocalDateTime(2026, 1, 1, 20, 0)

private val SessionDetailState.noteCount get() = feed.items.count { it is SessionFeedItem.Note }

private object OneSession : SessionNoteRepository {
    override fun observeAll(): Flow<List<SessionNote>> = flowOf(listOf(SessionNote(NOTE_ID, "Буря", evening, null)))

    override suspend fun getById(id: Long): SessionNote? = null

    override suspend fun upsert(sessionNote: SessionNote): Long = NOTE_ID

    override suspend fun delete(id: Long) = Unit

    override suspend fun setDates(dates: Map<Long, LocalDateTime>) = Unit

    override suspend fun makeOnlyLive(
        id: Long,
        now: LocalDateTime,
    ) = Unit
}

private object RoomCampaign : CampaignRepository by NoCampaigns {
    override fun observeCurrent(): Flow<Campaign?> =
        flowOf(Campaign("c1", "Пепел", CampaignStatus.LIVE, 0, null, null, room = CampaignRoom("room-1", true)))
}

private object NoPhrases : PhraseSnippetRepository {
    override fun observeAll(): Flow<List<String>> = flowOf(emptyList())

    override suspend fun add(text: String) = Unit

    override suspend fun remove(text: String) = Unit
}

private object NoFacts : CombatFactsSource {
    override fun observe(): Flow<CombatFacts> = flowOf(CombatFacts.EMPTY)
}

// another player's note and edit arriving in a room feed, the way the sync writes them in
@RunWith(RobolectricTestRunner::class)
class SessionRemoteEditPresenterTest {
    private val entries = FakeSessionEntryRepository(listOf(SessionEntry(1, NOTE_ID, evening, "Скарр просит треть")))
    private val rooms =
        FakeRoomRepository().apply {
            room.value =
                RoomDetails(
                    isOwner = true,
                    invite = RoomInvite("H7QM2P", Long.MAX_VALUE),
                    members = listOf(RoomParticipant("me", "Аня", isMe = true), RoomParticipant("dima", "Дима")),
                )
        }

    private fun presenter(scope: CoroutineScope): SessionDetailPresenter {
        val screen = SessionDetailScreen(NOTE_ID)
        return SessionDetailPresenter(
            screen,
            FakeNavigator(screen),
            OneSession,
            entries,
            FakeCombatRepository(),
            NoFacts,
            CodexRepositories(
                FakePartyRepository(),
                FakeNpcRepository(),
                FakeQuestRepository(),
                FakeLocationRepository(),
                FakeSpeciesRepository(),
                FakeItemRepository(),
                FakeNpcMergeRepository(),
                NoRecordEdits,
            ),
            UndoController(scope),
            AppPreferencesRepositoryImpl(MapSettings()),
            NoPhrases,
            ImageCompressor(),
            RoomCampaign,
            rooms,
        )
    }

    @Test
    fun `a note another player adds arrives and the notes already there do not`() =
        runTest {
            presenter(backgroundScope).withAndroidLocals().test {
                val loaded = awaitUntil { it.feed.inRoom && it.noteCount == 1 }
                assertTrue(
                    loaded.feed.remote.added
                        .isEmpty(),
                )

                entries.receive(SessionEntry(2, NOTE_ID, evening, "Руны светятся", authorUid = "dima"))
                assertEquals(setOf(2L), awaitUntil { it.noteCount == 2 }.feed.remote.added)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `a save by another player of the note being edited raises the bar and leaves the draft alone`() =
        runTest {
            presenter(backgroundScope).withAndroidLocals().test {
                awaitUntil { it.feed.inRoom && it.noteCount == 1 }.eventSink(SessionDetailEvent.EditEntryClicked(1))
                awaitUntil { it.editingEntryId == 1L }
                    .eventSink(SessionDetailEvent.DraftChanged("Скарр просит заложника", TextRange(22)))

                entries.receive(
                    SessionEntry(
                        1,
                        NOTE_ID,
                        evening,
                        "Скарр врёт",
                        edited = true,
                        editedBy = "dima",
                        previousBody = "Скарр просит треть",
                    ),
                )
                val raised = awaitUntil { it.remoteEdit != null }
                assertEquals("Дима", raised.remoteEdit?.name)
                assertEquals("Скарр просит заложника", raised.draft)

                raised.eventSink(SessionDetailEvent.RemoteEditShown)
                assertEquals(true, awaitUntil { it.lastEdit != null }.lastEdit?.whileEditing)

                raised.eventSink(SessionDetailEvent.CancelEditEntryClicked)
                assertNull(awaitUntil { it.editingEntryId == null }.remoteEdit)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
