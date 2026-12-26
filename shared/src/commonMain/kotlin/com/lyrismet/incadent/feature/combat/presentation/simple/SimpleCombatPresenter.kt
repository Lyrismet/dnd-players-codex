package com.lyrismet.incadent.feature.combat.presentation.simple

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.lyrismet.incadent.core.analytics.LocalAnalyticsTracker
import com.lyrismet.incadent.core.analytics.action
import com.lyrismet.incadent.core.calc.CalcExpression
import com.lyrismet.incadent.core.dice.DiceHistory
import com.lyrismet.incadent.core.dice.presentDiceSheet
import com.lyrismet.incadent.core.errors.rememberGuardedScope
import com.lyrismet.incadent.core.format.orDash
import com.lyrismet.incadent.core.preferences.AppPreferencesRepository
import com.lyrismet.incadent.core.review.ReviewPrompt
import com.lyrismet.incadent.core.toast.ToastMessage
import com.lyrismet.incadent.core.toast.autoDismiss
import com.lyrismet.incadent.core.undo.UndoController
import com.lyrismet.incadent.feature.codex.domain.model.CharacterVitals
import com.lyrismet.incadent.feature.codex.domain.model.PartyMember
import com.lyrismet.incadent.feature.codex.domain.repository.CodexRepositories
import com.lyrismet.incadent.feature.combat.domain.model.Combat
import com.lyrismet.incadent.feature.combat.domain.model.Combatant
import com.lyrismet.incadent.feature.combat.domain.repository.CombatRepository
import com.lyrismet.incadent.feature.combat.domain.round.SimpleFightEnd
import com.lyrismet.incadent.feature.combat.domain.round.SimpleFightLine
import com.lyrismet.incadent.feature.combat.domain.round.TurnPosition
import com.lyrismet.incadent.feature.combat.domain.round.freeSlots
import com.lyrismet.incadent.feature.combat.domain.round.previousTurn
import com.lyrismet.incadent.feature.combat.domain.round.simpleLine
import com.lyrismet.incadent.feature.combat.presentation.list.CombatListScreen
import com.lyrismet.incadent.feature.combat.presentation.prep.HpMode
import com.lyrismet.incadent.feature.combat.presentation.prep.HpPadState
import com.lyrismet.incadent.feature.combat.presentation.round.CombatRoundEvent
import com.lyrismet.incadent.feature.combat.presentation.round.MagicSources
import com.lyrismet.incadent.feature.combat.presentation.round.MarkDraft
import com.lyrismet.incadent.feature.combat.presentation.round.MarkHandler
import com.lyrismet.incadent.feature.combat.presentation.round.RoundEditor
import com.lyrismet.incadent.feature.combat.presentation.round.conditionGroups
import com.lyrismet.incadent.feature.combat.presentation.round.markSheetFor
import com.lyrismet.incadent.feature.combat.presentation.round.panelCustoms
import com.lyrismet.incadent.feature.combat.presentation.round.panelTags
import com.lyrismet.incadent.feature.combat.presentation.round.rememberRoundMagic
import com.lyrismet.incadent.feature.combat.presentation.sessionForFight
import com.lyrismet.incadent.feature.me.domain.HitPointMode
import com.lyrismet.incadent.feature.me.domain.currentHp
import com.lyrismet.incadent.feature.me.domain.featureResources
import com.lyrismet.incadent.feature.me.domain.hit
import com.lyrismet.incadent.feature.me.domain.hitInFight
import com.lyrismet.incadent.feature.me.presentation.vitals.characterLine
import com.lyrismet.incadent.feature.session.domain.repository.SessionEntryRepository
import com.lyrismet.incadent.feature.session.domain.repository.SessionNoteRepository
import com.lyrismet.incadent.feature.session.domain.sessionNumberLabels
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.combat_hp_preview_now
import incadent.shared.generated.resources.combat_hp_preview_unset
import incadent.shared.generated.resources.combat_list_rounds
import incadent.shared.generated.resources.combat_simple_hp_span
import incadent.shared.generated.resources.combat_simple_note
import incadent.shared.generated.resources.combat_simple_note_slots
import incadent.shared.generated.resources.combat_simple_saved
import incadent.shared.generated.resources.combat_simple_slots
import incadent.shared.generated.resources.error_action_failed
import incadent.shared.generated.resources.new_session_default_title
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

/** what the keypad of "Урон" or "Лечение" has typed */
internal data class HpDraft(
    val mode: HitPointMode,
    val expr: CalcExpression = CalcExpression(),
) {
    /** the draft after a key of the keypad, the "+" starts another number of the sum */
    fun typed(event: CombatRoundEvent): HpDraft =
        when (event) {
            is CombatRoundEvent.HpDigit -> copy(expr = expr.digit(event.digit))
            CombatRoundEvent.HpBackspace -> copy(expr = expr.backspace())
            CombatRoundEvent.HpCleared -> copy(expr = CalcExpression())
            CombatRoundEvent.HpPlus -> copy(expr = expr.plus())
            else -> this
        }
}

/** loads the fight of the own character and changes it, the hit points and counters go through the sheet of "Я" */
@Suppress("LongParameterList")
class SimpleCombatPresenter(
    private val combatId: Long,
    private val navigator: Navigator,
    private val combatRepository: CombatRepository,
    private val codexRepositories: CodexRepositories,
    private val sessionNoteRepository: SessionNoteRepository,
    private val sessionEntryRepository: SessionEntryRepository,
    private val appPreferencesRepository: AppPreferencesRepository,
    private val undoController: UndoController,
    private val review: ReviewPrompt,
    private val magicSources: MagicSources,
    private val diceHistory: DiceHistory,
) : Presenter<SimpleCombatState> {
    private val editLock = Mutex()

    @Suppress("LongMethod", "CyclomaticComplexMethod")
    @Composable
    override fun present(): SimpleCombatState {
        val analytics = LocalAnalyticsTracker.current
        val combat by combatRepository.observe(combatId).collectAsState(initial = null)
        val party by remember { codexRepositories.partyRepository.observeAll() }.collectAsState(initial = null)
        val customs by combatRepository.observeCustomConditions().collectAsState(initial = emptyList())
        val spellsOpen by appPreferencesRepository.observeFightSpellsOpen().collectAsState(initial = false)
        val member = combat?.combatants?.firstOrNull()
        val character = party?.firstOrNull { it.id == member?.partyMemberId }
        val characterId = character?.id
        val vitals by remember(characterId) {
            characterId?.let(magicSources.sheets::observeVitals) ?: flowOf(null)
        }.collectAsState(initial = null)
        val resources by remember(characterId) {
            characterId?.let(magicSources.resources::observe) ?: flowOf(emptyList())
        }.collectAsState(initial = emptyList())
        val toast = remember { mutableStateOf<ToastMessage?>(null) }
        toast.autoDismiss()
        val failedText = stringResource(Res.string.error_action_failed)
        val scope = rememberGuardedScope { toast.value = ToastMessage(failedText) }
        val editor =
            remember(scope) {
                RoundEditor(
                    combatId,
                    combatRepository,
                    codexRepositories,
                    editLock,
                    undoController,
                    { toast.value = ToastMessage(it) },
                ) { block -> scope.launch { block() } }
            }
        val selected = remember(member?.id) { mutableStateOf(member?.id) }
        val markDraft = remember { mutableStateOf<MarkDraft?>(null) }
        val markHandler = MarkHandler(editor, selected, markDraft, combatRepository)
        val magic =
            rememberRoundMagic(magicSources, party.orEmpty(), member, combat, combatRepository, undoController, scope)
        var conditionsOpen by remember { mutableStateOf(false) }
        val dice = presentDiceSheet(diceHistory)
        var hpDraft by remember { mutableStateOf<HpDraft?>(null) }
        var endStep by remember { mutableStateOf(SimpleEnd.Closed) }
        val sessionTitle = stringResource(Res.string.new_session_default_title)

        val onRound = { event: CombatRoundEvent ->
            val draft = hpDraft
            when (event) {
                is CombatRoundEvent.MarkEvent -> markHandler.onEvent(event, customs)
                is CombatRoundEvent.ConditionToggled ->
                    member?.let {
                        editor.withMember(it.id) { c, m -> editor.actions.toggleCondition(c, m, event.condition) }
                    }
                is CombatRoundEvent.HpDigit,
                CombatRoundEvent.HpBackspace,
                CombatRoundEvent.HpPlus,
                CombatRoundEvent.HpCleared,
                -> hpDraft = draft?.typed(event)
                CombatRoundEvent.HpPadClosed -> hpDraft = null
                CombatRoundEvent.HpApplied ->
                    draft?.takeIf { it.expr.raw.isNotEmpty() }?.let { d ->
                        hpDraft = null
                        val amount = d.expr.value()
                        scope.launch {
                            when {
                                character != null -> {
                                    val first = character.withFirstFightHp(d.mode, amount)
                                    if (first != null) {
                                        codexRepositories.partyRepository.upsert(first)
                                    } else {
                                        magicSources.sheets.updateVitals(character.id) { it.hit(d.mode, amount) }
                                    }
                                }
                                // the character was deleted, the fight keeps its own copy of the hit points
                                member != null -> {
                                    val after = member.vitals().hitInFight(d.mode, amount)
                                    combatRepository.updateCombatant(
                                        member.copy(
                                            hpMax = after.hpMax,
                                            hpCurrent = after.hpCurrent,
                                            tempHp = after.tempHp,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                else -> Unit
            }
        }
        val sink: (SimpleCombatEvent) -> Unit = { event ->
            analytics.action("SimpleCombat", event)
            when (event) {
                is SimpleCombatEvent.Round -> onRound(event.event)
                is SimpleCombatEvent.Spells -> magic.handle(event.event)
                is SimpleCombatEvent.HpOpened -> hpDraft = HpDraft(event.mode)
                SimpleCombatEvent.ReactionToggled ->
                    member?.let { editor.withMember(it.id) { _, m -> editor.actions.toggleReaction(m) } }
                SimpleCombatEvent.SpellsToggled -> appPreferencesRepository.setFightSpellsOpen(!spellsOpen)
                SimpleCombatEvent.ConditionsOpened -> conditionsOpen = true
                SimpleCombatEvent.ConditionsClosed -> conditionsOpen = false
                SimpleCombatEvent.DiceOpened -> dice.open()
                SimpleCombatEvent.NextRound -> member?.let { editor.next(setOf(it.id)) {} }
                SimpleCombatEvent.PreviousRound -> member?.let { editor.previous(setOf(it.id)) {} }
                SimpleCombatEvent.EndRequested -> endStep = SimpleEnd.Choosing
                SimpleCombatEvent.EndDismissed -> endStep = SimpleEnd.Closed
                SimpleCombatEvent.DeleteClicked -> endStep = SimpleEnd.ConfirmingDelete
                SimpleCombatEvent.SaveClicked -> {
                    endStep = SimpleEnd.Closed
                    scope.launch {
                        val fight = editor.fresh() ?: return@launch
                        end(fight, freeSlots(resources), sessionTitle)
                    }
                }
                SimpleCombatEvent.DeleteConfirmed -> {
                    endStep = SimpleEnd.Closed
                    scope.launch {
                        combatRepository.delete(combatId)
                        navigator.resetRoot(CombatListScreen)
                    }
                }
            }
        }

        val current = combat
        // a deleted character leaves the fight on the copy it keeps of the name and the hit points
        if (current == null || member == null || party == null) return SimpleCombatState(eventSink = sink)
        val shownVitals =
            character?.let { vitals ?: CharacterVitals(hpMax = it.hpMax, hpCurrent = it.hpCurrent) } ?: member.vitals()
        return SimpleCombatState(
            isLoading = false,
            round = current.round,
            canGoBack = previousTurn(current.combatants, TurnPosition(current.round, current.turn)) != null,
            name = character?.name ?: member.name,
            characterLine =
                character
                    ?.let {
                        characterLine(it.race, it.characterClass, it.subclass, it.level, it.classes)
                    }.orEmpty(),
            vitals = shownVitals,
            tags = panelTags(member, current.round),
            conditions = conditionGroups(member),
            customs = panelCustoms(member, customs),
            conditionsOpen = conditionsOpen,
            magic = magic.stateFor(member.id),
            spellsOpen = spellsOpen,
            resources = featureResources(resources),
            reactionAvailable = member.reactionAvailable,
            hpPad = hpDraft?.let { SimpleHpPad(it.mode, padState(it, character?.name ?: member.name, shownVitals)) },
            markSheet = markSheetFor(markDraft.value, current),
            end = endStep,
            toast = toast.value,
            dice = dice.state,
            eventSink = sink,
        )
    }

    /** the fight closes with its note in the session, the bar under the list can take it back */
    private suspend fun end(
        fight: Combat,
        slotsNow: Int,
        sessionTitle: String,
    ) {
        val note = noteText(fight.simpleLine(slotsNow))
        val now = now()
        val sessionId = sessionNoteRepository.sessionForFight(fight.sessionNoteId, sessionTitle, now)
        val undo = SimpleFightEnd(combatRepository, sessionEntryRepository).finish(fight, sessionId, note, now)
        val numbering = appPreferencesRepository.observeSessionNumbering().first()
        val label =
            sessionNoteRepository
                .observeAll()
                .first()
                .sessionNumberLabels(numbering)[sessionId]
                .orEmpty()
        undoController.showPlain(getString(Res.string.combat_simple_saved, label), onKept = review::ask) { undo() }
        navigator.resetRoot(CombatListScreen)
    }
}

private fun Combatant.vitals() = CharacterVitals(hpMax = hpMax, hpCurrent = hpCurrent, tempHp = tempHp)

/** the record to save when a number is typed before the maximum is known, null once it is set */
internal fun PartyMember.withFirstFightHp(
    mode: HitPointMode,
    amount: Int,
): PartyMember? {
    if (hpMax != null) return null
    // the maximum lives in the party record, the vitals write does not carry it
    val after = CharacterVitals(hpMax, hpCurrent).hitInFight(mode, amount)
    return copy(hpMax = after.hpMax, hpCurrent = after.hpCurrent)
}

@Composable
private fun padState(
    draft: HpDraft,
    name: String,
    vitals: CharacterVitals,
): HpPadState {
    val max = vitals.hpMax
    return HpPadState(
        name = name,
        mode = HpMode.HP,
        result = if (draft.expr.raw.isEmpty()) "0" else draft.expr.value().toString(),
        preview =
            if (max == null) {
                stringResource(Res.string.combat_hp_preview_unset)
            } else {
                stringResource(Res.string.combat_hp_preview_now, vitals.currentHp, max)
            },
        canApply = draft.expr.raw.isNotEmpty(),
        modesVisible = false,
        expr = draft.expr.display(),
        withPlus = true,
    )
}

/** "Бой · 4 раунда · хиты 23 → 9 · 2 ячейки", the slots are left out when none were spent */
private suspend fun noteText(line: SimpleFightLine): String {
    val rounds = getPluralString(Res.plurals.combat_list_rounds, line.rounds, line.rounds)
    val hp = getString(Res.string.combat_simple_hp_span, line.hpStart.orDash(), line.hpEnd.orDash())
    if (line.slotsSpent == 0) return getString(Res.string.combat_simple_note, rounds, hp)
    val slots = getPluralString(Res.plurals.combat_simple_slots, line.slotsSpent, line.slotsSpent)
    return getString(Res.string.combat_simple_note_slots, rounds, hp, slots)
}

private fun now(): LocalDateTime = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
