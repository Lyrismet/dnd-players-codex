package com.lyrismet.incadent.feature.session.presentation.detail

import androidx.compose.ui.text.TextRange
import com.lyrismet.incadent.core.portrait.ImageCompressor
import com.lyrismet.incadent.core.preferences.AppPreferencesRepositoryImpl
import com.lyrismet.incadent.core.undo.UndoController
import com.lyrismet.incadent.feature.campaign.data.remote.FakeRoomRepository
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
import com.lyrismet.incadent.feature.session.domain.model.SessionEntry
import com.lyrismet.incadent.feature.session.domain.model.SessionNote
import com.lyrismet.incadent.feature.session.domain.repository.SessionNoteRepository
import com.lyrismet.incadent.feature.session.presentation.route.SessionDetailScreen
import com.lyrismet.incadent.feature.settings.presentation.NoCampaigns
import com.lyrismet.incadent.feature.settings.presentation.NoPhrases
import com.lyrismet.incadent.testing.awaitUntil
import com.lyrismet.incadent.testing.testOnOneThread
import com.lyrismet.incadent.testing.withAndroidLocals
import com.russhwolf.settings.MapSettings
import com.slack.circuit.test.FakeNavigator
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

private const val NOTE_ID = 7L
private val evening = LocalDateTime(2026, 1, 1, 20, 0)

internal object OneSession : SessionNoteRepository {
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

internal object NoFacts : CombatFactsSource {
    override fun observe(): Flow<CombatFacts> = flowOf(CombatFacts.EMPTY)
}

// which note lights up with fresh ink, and that it goes out by itself
@RunWith(RobolectricTestRunner::class)
class SessionFreshInkPresenterTest {
    private val entries =
        FakeSessionEntryRepository(
            listOf(
                SessionEntry(1, NOTE_ID, evening, "Скарр просит треть"),
                SessionEntry(2, NOTE_ID, evening, "Руны светятся"),
            ),
        )

    private fun presenter(
        scope: CoroutineScope,
        focusEntryId: Long? = null,
    ): SessionDetailPresenter {
        val screen = SessionDetailScreen(NOTE_ID, focusEntryId)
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
            NoCampaigns,
            FakeRoomRepository(),
        )
    }

    @Test
    fun `a saved edit lights its note until the ink cools and does not count as a jump`() =
        runTest {
            presenter(backgroundScope).withAndroidLocals().testOnOneThread {
                awaitUntil { it.feed.items.isNotEmpty() }.eventSink(SessionDetailEvent.EditEntryClicked(1))
                awaitUntil { it.editingEntryId == 1L }
                    .eventSink(SessionDetailEvent.DraftChanged("Скарр врёт", TextRange(10)))
                val typed = awaitUntil { it.draft == "Скарр врёт" }
                assertNull(typed.feed.writtenEntryId)
                typed.eventSink(SessionDetailEvent.SubmitEntryClicked)

                val lit = awaitUntil { it.feed.writtenEntryId != null }
                assertEquals(1L, lit.feed.writtenEntryId)
                assertNull(lit.feed.highlightedEntryId)
                awaitUntil { it.feed.writtenEntryId == null }
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `a jump from related notes lights the note and the ink cools`() =
        runTest {
            presenter(backgroundScope, focusEntryId = 2).withAndroidLocals().testOnOneThread {
                val lit = awaitUntil { it.feed.focusIndex != null }
                assertEquals(2L, lit.feed.highlightedEntryId)
                awaitUntil { it.feed.highlightedEntryId == null }
                cancelAndIgnoreRemainingEvents()
            }
        }
}
