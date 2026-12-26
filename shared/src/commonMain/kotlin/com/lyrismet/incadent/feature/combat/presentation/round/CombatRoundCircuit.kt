package com.lyrismet.incadent.feature.combat.presentation.round

import com.lyrismet.incadent.core.dice.DiceHistory
import com.lyrismet.incadent.core.portrait.ImageCompressor
import com.lyrismet.incadent.core.undo.UndoController
import com.lyrismet.incadent.feature.codex.domain.repository.CharacterResourceRepository
import com.lyrismet.incadent.feature.codex.domain.repository.CharacterSheetRepository
import com.lyrismet.incadent.feature.codex.domain.repository.CharacterSpellRepository
import com.lyrismet.incadent.feature.codex.domain.repository.CodexRepositories
import com.lyrismet.incadent.feature.codex.domain.repository.NpcMergeRepository
import com.lyrismet.incadent.feature.combat.domain.repository.CombatRepository
import com.lyrismet.incadent.feature.combat.domain.repository.HitObservationRepository
import com.lyrismet.incadent.feature.me.presentation.spells.SpellImportDeps
import com.lyrismet.incadent.feature.session.domain.repository.SessionEntryRepository
import com.lyrismet.incadent.feature.session.domain.repository.SessionNoteRepository
import com.slack.circuit.runtime.CircuitContext
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.runtime.screen.Screen
import com.slack.circuit.runtime.ui.Ui
import com.slack.circuit.runtime.ui.ui
import com.slack.circuit.serialization.CircuitSerializerRegistration
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides

@Inject
@ContributesIntoSet(AppScope::class)
@Suppress("LongParameterList")
class CombatRoundPresenterFactory(
    private val combatRepository: CombatRepository,
    private val sessionNoteRepository: SessionNoteRepository,
    private val sessionEntryRepository: SessionEntryRepository,
    private val codexRepositories: CodexRepositories,
    private val npcMerge: NpcMergeRepository,
    private val hitObservationRepository: HitObservationRepository,
    private val imageCompressor: ImageCompressor,
    private val undoController: UndoController,
    private val spellRepository: CharacterSpellRepository,
    private val resourceRepository: CharacterResourceRepository,
    private val sheetRepository: CharacterSheetRepository,
    private val spellImport: SpellImportDeps,
    private val diceHistory: DiceHistory,
) : Presenter.Factory {
    override fun create(
        screen: Screen,
        navigator: Navigator,
        context: CircuitContext,
    ): Presenter<*>? =
        when (screen) {
            is CombatRoundScreen ->
                CombatRoundPresenter(
                    screen.combatId,
                    navigator,
                    combatRepository,
                    sessionNoteRepository,
                    sessionEntryRepository,
                    codexRepositories,
                    npcMerge,
                    hitObservationRepository,
                    imageCompressor,
                    undoController,
                    MagicSources(spellRepository, resourceRepository, sheetRepository, spellImport),
                    diceHistory,
                )
            else -> null
        }
}

@Inject
@ContributesIntoSet(AppScope::class)
class CombatRoundUiFactory : Ui.Factory {
    override fun create(
        screen: Screen,
        context: CircuitContext,
    ): Ui<*>? =
        when (screen) {
            is CombatRoundScreen -> ui<CombatRoundState> { state, modifier -> CombatRoundUi(state, modifier) }
            else -> null
        }
}

@BindingContainer
@ContributesTo(AppScope::class)
object CombatRoundScreenBindings {
    @Provides
    @IntoSet
    fun provideCombatRoundScreenRegistration(): CircuitSerializerRegistration =
        CircuitSerializerRegistration { it.subclass(CombatRoundScreen::class, CombatRoundScreen.serializer()) }
}
