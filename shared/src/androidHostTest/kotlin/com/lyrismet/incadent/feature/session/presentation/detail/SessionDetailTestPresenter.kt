package com.lyrismet.incadent.feature.session.presentation.detail

import com.lyrismet.incadent.core.portrait.ImageCompressor
import com.lyrismet.incadent.core.preferences.AppPreferencesRepositoryImpl
import com.lyrismet.incadent.core.undo.UndoController
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.codex.domain.repository.CodexRepositories
import com.lyrismet.incadent.feature.codex.presentation.summary.FakeItemRepository
import com.lyrismet.incadent.feature.codex.presentation.summary.FakeLocationRepository
import com.lyrismet.incadent.feature.codex.presentation.summary.FakeNpcMergeRepository
import com.lyrismet.incadent.feature.codex.presentation.summary.FakeNpcRepository
import com.lyrismet.incadent.feature.codex.presentation.summary.FakePartyRepository
import com.lyrismet.incadent.feature.codex.presentation.summary.FakeQuestRepository
import com.lyrismet.incadent.feature.codex.presentation.summary.FakeSpeciesRepository
import com.lyrismet.incadent.feature.combat.domain.preparation.FakeCombatRepository
import com.lyrismet.incadent.feature.combat.domain.repository.CombatFactsSource
import com.lyrismet.incadent.feature.combat.domain.repository.CombatRepository
import com.lyrismet.incadent.feature.combat.domain.results.CombatFacts
import com.lyrismet.incadent.feature.session.domain.model.SessionNote
import com.lyrismet.incadent.feature.session.domain.repository.SessionEntryRepository
import com.lyrismet.incadent.feature.session.domain.repository.SessionNoteRepository
import com.lyrismet.incadent.feature.session.presentation.route.SessionDetailScreen
import com.lyrismet.incadent.feature.settings.presentation.NoCampaigns
import com.lyrismet.incadent.feature.settings.presentation.NoPhrases
import com.russhwolf.settings.MapSettings
import com.slack.circuit.test.FakeNavigator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDateTime

internal const val NOTE_ID = 7L
internal val evening = LocalDateTime(2026, 1, 1, 20, 0)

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

private object NoFacts : CombatFactsSource {
    override fun observe(): Flow<CombatFacts> = flowOf(CombatFacts.EMPTY)
}

/** the presenter of the one session [NOTE_ID] on fakes */
@Suppress("LongParameterList")
internal fun sessionDetailPresenter(
    scope: CoroutineScope,
    entries: SessionEntryRepository,
    focusEntryId: Long? = null,
    combats: CombatRepository = FakeCombatRepository(),
    party: FakePartyRepository = FakePartyRepository(),
    places: FakeLocationRepository = FakeLocationRepository(),
    campaigns: CampaignRepository = NoCampaigns,
): SessionDetailPresenter {
    val screen = SessionDetailScreen(NOTE_ID, focusEntryId)
    return SessionDetailPresenter(
        screen,
        FakeNavigator(screen),
        OneSession,
        entries,
        combats,
        NoFacts,
        CodexRepositories(
            party,
            FakeNpcRepository(),
            FakeQuestRepository(),
            places,
            FakeSpeciesRepository(),
            FakeItemRepository(),
            FakeNpcMergeRepository(),
        ),
        UndoController(scope),
        AppPreferencesRepositoryImpl(MapSettings()),
        NoPhrases,
        ImageCompressor(),
        campaigns,
    )
}
