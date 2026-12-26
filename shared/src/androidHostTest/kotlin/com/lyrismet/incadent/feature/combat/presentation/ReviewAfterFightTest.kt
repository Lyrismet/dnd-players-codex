package com.lyrismet.incadent.feature.combat.presentation

import com.lyrismet.incadent.core.analytics.NoOpAnalyticsTracker
import com.lyrismet.incadent.core.dice.DiceEvent
import com.lyrismet.incadent.core.dice.DiceHistory
import com.lyrismet.incadent.core.preferences.AppPreferencesRepositoryImpl
import com.lyrismet.incadent.core.review.ReviewPrompt
import com.lyrismet.incadent.core.undo.UndoController
import com.lyrismet.incadent.feature.codex.data.CharacterResourceRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.CharacterSheetRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.CharacterSpellRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.ItemRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.LocationRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.NpcMergeRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.NpcRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.PartyRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.QuestRepositoryImpl
import com.lyrismet.incadent.feature.codex.data.SpeciesRepositoryImpl
import com.lyrismet.incadent.feature.codex.domain.repository.CharacterPlayers
import com.lyrismet.incadent.feature.codex.domain.repository.CodexRepositories
import com.lyrismet.incadent.feature.codex.domain.repository.NoRecordEdits
import com.lyrismet.incadent.feature.codex.domain.repository.SpellImporter
import com.lyrismet.incadent.feature.combat.data.CombatRepositoryImpl
import com.lyrismet.incadent.feature.combat.data.HitObservationRepositoryImpl
import com.lyrismet.incadent.feature.combat.domain.model.CombatPhase
import com.lyrismet.incadent.feature.combat.domain.model.CombatSide
import com.lyrismet.incadent.feature.combat.domain.model.CombatState
import com.lyrismet.incadent.feature.combat.domain.model.Combatant
import com.lyrismet.incadent.feature.combat.presentation.list.CombatListScreen
import com.lyrismet.incadent.feature.combat.presentation.results.CombatResultsEvent
import com.lyrismet.incadent.feature.combat.presentation.results.CombatResultsPresenter
import com.lyrismet.incadent.feature.combat.presentation.results.CombatResultsScreen
import com.lyrismet.incadent.feature.combat.presentation.round.CombatRoundScreen
import com.lyrismet.incadent.feature.combat.presentation.round.MagicSources
import com.lyrismet.incadent.feature.combat.presentation.simple.SimpleCombatEvent
import com.lyrismet.incadent.feature.combat.presentation.simple.SimpleCombatPresenter
import com.lyrismet.incadent.feature.me.presentation.spells.SpellImportDeps
import com.lyrismet.incadent.feature.session.data.SessionEntryRepositoryImpl
import com.lyrismet.incadent.feature.session.data.SessionNoteRepositoryImpl
import com.lyrismet.incadent.persistence.TestDatabase
import com.lyrismet.incadent.testing.awaitUntil
import com.lyrismet.incadent.testing.testOnOneThread
import com.lyrismet.incadent.testing.withAndroidLocals
import com.russhwolf.settings.MapSettings
import com.slack.circuit.test.FakeNavigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** "Сохранить в сессию" of both kinds of a fight leads to the review once the undo bar is gone */
@RunWith(RobolectricTestRunner::class)
class ReviewAfterFightTest {
    private val db = TestDatabase()
    private val combats = CombatRepositoryImpl(db.database, db.current)
    private val notes = SessionNoteRepositoryImpl(db.database, db.current)
    private val npcs = NpcRepositoryImpl(db.database, db.current)
    private val sheets = CharacterSheetRepositoryImpl(db.database, db.current)
    private val codex =
        CodexRepositories(
            PartyRepositoryImpl(db.database, db.current, CharacterPlayers.None),
            npcs,
            QuestRepositoryImpl(db.database, db.current),
            LocationRepositoryImpl(db.database, db.current),
            SpeciesRepositoryImpl(db.database, db.current),
            ItemRepositoryImpl(db.database, db.current),
            NpcMergeRepositoryImpl(db.database, db.current, npcs),
            NoRecordEdits,
        )
    private val preferences = AppPreferencesRepositoryImpl(MapSettings())
    private val review = ReviewPrompt(MapSettings())

    private suspend fun fight(): Long {
        val id = combats.create(null, LocalDateTime.parse("2026-12-20T21:00"))
        combats.addCombatant(
            id,
            Combatant(
                id = 0,
                name = "Измарк",
                side = CombatSide.PARTY,
                npcId = null,
                speciesId = null,
                partyMemberId = null,
                enteredWhole = true,
                state = CombatState.WHOLE,
                joinedRound = 1,
                deathSuccesses = 0,
                deathFailures = 0,
            ),
        )
        return id
    }

    // the virtual clock of the test skips the five seconds of the bar while the database answers
    private fun TestScope.undoOnRealClock() = UndoController(backgroundScope + Dispatchers.Default)

    private suspend fun assertAskedAfterBar(undo: UndoController) {
        undo.current.filterNotNull().first()
        assertFalse(review.requested.value)
        undo.dismiss()
        assertTrue(review.requested.value)
    }

    @Test
    fun `saving the results asks for the review`() =
        runTest {
            val undo = undoOnRealClock()
            val screen = CombatResultsScreen(fight())
            resultsPresenter(screen, FakeNavigator(screen), undo).withAndroidLocals().testOnOneThread {
                awaitUntil { it.loaded }.eventSink(CombatResultsEvent.SaveClicked)
                assertAskedAfterBar(undo)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `undo after the results opens the fight again and asks nothing`() =
        runTest {
            val undo = undoOnRealClock()
            val screen = CombatResultsScreen(fight())
            val navigator = FakeNavigator(screen)
            resultsPresenter(screen, navigator, undo).withAndroidLocals().testOnOneThread {
                awaitUntil { it.loaded }.eventSink(CombatResultsEvent.SaveClicked)
                assertEquals(CombatListScreen, navigator.awaitResetRoot().newRoot)
                undo.undo()
                assertEquals(CombatRoundScreen(screen.combatId), navigator.awaitResetRoot().newRoot)
                assertEquals(CombatPhase.ONGOING, combats.observe(screen.combatId).first()?.phase)
                assertFalse(review.requested.value)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `saving a simple fight asks for the review`() =
        runTest {
            val undo = undoOnRealClock()
            simplePresenter(fight(), undo).withAndroidLocals().testOnOneThread {
                awaitUntil { !it.isLoading }.eventSink(SimpleCombatEvent.SaveClicked)
                assertAskedAfterBar(undo)
                cancelAndIgnoreRemainingEvents()
            }
        }

    // the real simple fight wires the dice sheet, the sheet itself is tested in DiceSheetPresenterTest
    @Test
    fun `the d20 button of a simple fight opens the dice sheet and closing hides it`() =
        runTest {
            simplePresenter(fight(), undoOnRealClock()).withAndroidLocals().testOnOneThread {
                awaitUntil { !it.isLoading && it.dice == null }.eventSink(SimpleCombatEvent.DiceOpened)
                checkNotNull(awaitUntil { it.dice != null }.dice).eventSink(DiceEvent.Closed)
                awaitUntil { it.dice == null }
                cancelAndIgnoreRemainingEvents()
            }
        }

    private fun resultsPresenter(
        screen: CombatResultsScreen,
        navigator: FakeNavigator,
        undo: UndoController,
    ) = CombatResultsPresenter(
        screen,
        navigator,
        combats,
        notes,
        HitObservationRepositoryImpl(db.database, db.current),
        codex,
        sheets,
        preferences,
        undo,
        review,
    )

    private fun simplePresenter(
        id: Long,
        undo: UndoController,
    ) = SimpleCombatPresenter(
        id,
        FakeNavigator(CombatResultsScreen(id)),
        combats,
        codex,
        notes,
        SessionEntryRepositoryImpl(db.database, db.current),
        preferences,
        undo,
        review,
        MagicSources(
            CharacterSpellRepositoryImpl(db.database, db.current),
            CharacterResourceRepositoryImpl(db.database, db.current),
            sheets,
            SpellImportDeps(NoImport, NoOpAnalyticsTracker),
        ),
        DiceHistory(),
    )
}

private object NoImport : SpellImporter {
    override suspend fun import(link: String) = error("unused")
}
