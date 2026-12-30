package com.lyrismet.incadent.feature.session.presentation.list

import com.lyrismet.incadent.core.file.ImportSource
import com.lyrismet.incadent.core.portrait.ImageCompressor
import com.lyrismet.incadent.core.preferences.AppPreferencesRepository
import com.lyrismet.incadent.core.preferences.AppPreferencesRepositoryImpl
import com.lyrismet.incadent.core.undo.UndoController
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.codex.data.CharacterSheetRepositoryImpl
import com.lyrismet.incadent.feature.codex.domain.repository.CodexRepositories
import com.lyrismet.incadent.feature.codex.presentation.summary.FakeItemRepository
import com.lyrismet.incadent.feature.codex.presentation.summary.FakeLocationRepository
import com.lyrismet.incadent.feature.codex.presentation.summary.FakeNpcMergeRepository
import com.lyrismet.incadent.feature.codex.presentation.summary.FakeNpcRepository
import com.lyrismet.incadent.feature.codex.presentation.summary.FakePartyRepository
import com.lyrismet.incadent.feature.codex.presentation.summary.FakeQuestRepository
import com.lyrismet.incadent.feature.codex.presentation.summary.FakeSpeciesRepository
import com.lyrismet.incadent.feature.combat.domain.model.CombatOutcome
import com.lyrismet.incadent.feature.combat.domain.preparation.FakeCombatRepository
import com.lyrismet.incadent.feature.combat.domain.repository.CombatFactsSource
import com.lyrismet.incadent.feature.combat.domain.repository.CombatRepository
import com.lyrismet.incadent.feature.combat.domain.results.CombatFacts
import com.lyrismet.incadent.feature.session.data.DowntimeRepositoryImpl
import com.lyrismet.incadent.feature.session.data.SessionEntryRepositoryImpl
import com.lyrismet.incadent.feature.session.data.SessionNoteRepositoryImpl
import com.lyrismet.incadent.feature.session.domain.DowntimeLedger
import com.lyrismet.incadent.feature.session.domain.model.SessionNote
import com.lyrismet.incadent.feature.session.presentation.route.SessionDetailScreen
import com.lyrismet.incadent.feature.settings.presentation.NoCampaigns
import com.lyrismet.incadent.persistence.TestDatabase
import com.lyrismet.incadent.testing.awaitUntil
import com.lyrismet.incadent.testing.testOnOneThread
import com.lyrismet.incadent.testing.withAndroidLocals
import com.russhwolf.settings.MapSettings
import com.slack.circuit.runtime.Navigator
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
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private object NoFights : CombatFactsSource {
    override fun observe(): Flow<CombatFacts> = flowOf(CombatFacts.EMPTY)
}

// the presenter of the list over a test database, the codex is empty
internal fun sessionListPresenter(
    db: TestDatabase,
    scope: CoroutineScope,
    navigator: Navigator = FakeNavigator(SessionListScreen),
    preferences: AppPreferencesRepository = AppPreferencesRepositoryImpl(MapSettings()),
    campaigns: CampaignRepository = NoCampaigns,
    combats: CombatRepository = FakeCombatRepository(),
): SessionListPresenter {
    val items = FakeItemRepository()
    return SessionListPresenter(
        navigator,
        SessionNoteRepositoryImpl(db.database, db.current),
        SessionEntryRepositoryImpl(db.database, db.current),
        NoFights,
        CodexRepositories(
            FakePartyRepository(),
            FakeNpcRepository(),
            FakeQuestRepository(),
            FakeLocationRepository(),
            FakeSpeciesRepository(),
            items,
            FakeNpcMergeRepository(),
        ),
        UndoController(scope),
        preferences,
        campaigns,
        ImportSource(),
        ImageCompressor(),
        DowntimeRepositoryImpl(db.database, db.current),
        DowntimeLedger(CharacterSheetRepositoryImpl(db.database, db.current), items),
        combats,
    )
}

// when the notes search is offered, what a query shows and where a found note leads
@RunWith(RobolectricTestRunner::class)
class NoteSearchPresenterTest {
    private val db = TestDatabase()
    private val notes = SessionNoteRepositoryImpl(db.database, db.current)
    private val entries = SessionEntryRepositoryImpl(db.database, db.current)
    private val combats = FakeCombatRepository()
    private val navigator = FakeNavigator(SessionListScreen)

    private suspend fun session(day: Int): Long =
        LocalDateTime(2026, 1, day, 20, 0).let { notes.upsert(SessionNote(0, "S$day", it, endedAt = it)) }

    private fun presenter(scope: CoroutineScope) = sessionListPresenter(db, scope, navigator, combats = combats)

    @Test
    fun `a single session offers no search`() =
        runTest {
            session(1)
            presenter(backgroundScope).withAndroidLocals().testOnOneThread {
                assertFalse(awaitUntil { it.sessions.size == 1 }.noteSearch.available)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `a query lists the found notes and a tap opens the session at the note`() =
        runTest {
            val old = session(1)
            session(2)
            val hit = entries.add(old, "У трактирщика есть ключ")
            entries.add(old, "Спали до утра")
            presenter(backgroundScope).withAndroidLocals().testOnOneThread {
                awaitUntil { it.noteSearch.available }.eventSink(SessionListEvent.SearchQueryChanged("трак"))
                val found =
                    awaitUntil {
                        it.noteSearch.results
                            ?.days
                            ?.isNotEmpty() == true
                    }
                val day =
                    found.noteSearch.results
                        ?.days
                        .orEmpty()
                        .single()
                assertEquals("I", day.numberLabel)
                assertEquals(listOf(hit), day.notes.map { it.entryId })

                found.eventSink(SessionListEvent.FoundNoteClicked(day.sessionId, hit))
                assertEquals(SessionDetailScreen(old, focusEntryId = hit), navigator.awaitNextScreen())

                found.eventSink(SessionListEvent.SearchQueryChanged(""))
                assertNull(awaitUntil { it.noteSearch.query.isEmpty() }.noteSearch.results)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `a day with only a fight moves the number of the day after it`() =
        runTest {
            val old = session(1)
            session(2)
            entries.add(old, "ключ")
            val fightDay = LocalDateTime(2026, 1, 2, 20, 0)
            combats.finish(combats.create(old, fightDay), CombatOutcome.VICTORY, fightDay)
            presenter(backgroundScope).withAndroidLocals().testOnOneThread {
                awaitUntil { it.noteSearch.available }.eventSink(SessionListEvent.SearchQueryChanged("ключ"))
                val found = awaitUntil { it.noteSearch.results != null }.noteSearch.results
                // the session began on the 1st, the fight ended on the 2nd and the note is of today
                assertEquals(listOf(3), found?.days?.map { it.day })
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `the edit mode hides the search and leaving it brings the search back`() =
        runTest {
            session(1)
            session(2)
            presenter(backgroundScope).withAndroidLocals().testOnOneThread {
                val toggle = SessionListEvent.Order(SessionOrderEvent.EditToggled)
                awaitUntil { it.noteSearch.available }.eventSink(toggle)
                val editing = awaitUntil { it.editing }
                assertFalse(editing.noteSearch.available)
                editing.eventSink(toggle)
                assertTrue(awaitUntil { !it.editing }.noteSearch.available)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
