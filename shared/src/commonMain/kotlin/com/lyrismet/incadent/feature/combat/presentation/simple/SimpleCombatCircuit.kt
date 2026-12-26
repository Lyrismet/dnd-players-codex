package com.lyrismet.incadent.feature.combat.presentation.simple

import com.lyrismet.incadent.core.dice.DiceHistory
import com.lyrismet.incadent.core.preferences.AppPreferencesRepository
import com.lyrismet.incadent.core.review.ReviewPrompt
import com.lyrismet.incadent.core.undo.UndoController
import com.lyrismet.incadent.feature.codex.domain.repository.CharacterResourceRepository
import com.lyrismet.incadent.feature.codex.domain.repository.CharacterSheetRepository
import com.lyrismet.incadent.feature.codex.domain.repository.CharacterSpellRepository
import com.lyrismet.incadent.feature.codex.domain.repository.CodexRepositories
import com.lyrismet.incadent.feature.combat.domain.repository.CombatRepository
import com.lyrismet.incadent.feature.combat.presentation.round.MagicSources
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
class SimpleCombatPresenterFactory(
    private val combatRepository: CombatRepository,
    private val codexRepositories: CodexRepositories,
    private val sessionNoteRepository: SessionNoteRepository,
    private val sessionEntryRepository: SessionEntryRepository,
    private val appPreferencesRepository: AppPreferencesRepository,
    private val undoController: UndoController,
    private val review: ReviewPrompt,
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
            is SimpleCombatScreen ->
                SimpleCombatPresenter(
                    screen.combatId,
                    navigator,
                    combatRepository,
                    codexRepositories,
                    sessionNoteRepository,
                    sessionEntryRepository,
                    appPreferencesRepository,
                    undoController,
                    review,
                    MagicSources(spellRepository, resourceRepository, sheetRepository, spellImport),
                    diceHistory,
                )
            else -> null
        }
}

@Inject
@ContributesIntoSet(AppScope::class)
class SimpleCombatUiFactory : Ui.Factory {
    override fun create(
        screen: Screen,
        context: CircuitContext,
    ): Ui<*>? =
        when (screen) {
            is SimpleCombatScreen -> ui<SimpleCombatState> { state, modifier -> SimpleCombatUi(state, modifier) }
            else -> null
        }
}

@BindingContainer
@ContributesTo(AppScope::class)
object SimpleCombatScreenBindings {
    @Provides
    @IntoSet
    fun provideSimpleCombatScreenRegistration(): CircuitSerializerRegistration =
        CircuitSerializerRegistration { it.subclass(SimpleCombatScreen::class, SimpleCombatScreen.serializer()) }
}
