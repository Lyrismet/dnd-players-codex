package com.lyrismet.incadent.feature.combat.presentation.simple

import com.lyrismet.incadent.core.dice.DiceSheetState
import com.lyrismet.incadent.core.toast.ToastMessage
import com.lyrismet.incadent.feature.codex.domain.model.CharacterResource
import com.lyrismet.incadent.feature.codex.domain.model.CharacterVitals
import com.lyrismet.incadent.feature.combat.presentation.prep.HpPadState
import com.lyrismet.incadent.feature.combat.presentation.round.CombatRoundEvent
import com.lyrismet.incadent.feature.combat.presentation.round.ConditionGroupItem
import com.lyrismet.incadent.feature.combat.presentation.round.CustomItem
import com.lyrismet.incadent.feature.combat.presentation.round.MarkSheet
import com.lyrismet.incadent.feature.combat.presentation.round.PanelMark
import com.lyrismet.incadent.feature.me.domain.HitPointMode
import com.lyrismet.incadent.feature.me.presentation.spells.SpellsBlockState
import com.lyrismet.incadent.feature.me.presentation.spells.SpellsEvent
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.Screen
import kotlinx.serialization.Serializable

/** the fight of the player's own character alone, opened on the "Бой" tab instead of the preparation and the round */
@Serializable
data class SimpleCombatScreen(
    val combatId: Long,
) : Screen

data class SimpleCombatState(
    // the fight or the character has not arrived yet
    val isLoading: Boolean = true,
    val round: Int = 1,
    val canGoBack: Boolean = false,
    val name: String = "",
    val characterLine: String = "",
    val vitals: CharacterVitals = CharacterVitals(hpMax = null, hpCurrent = null),
    // the concentration, the marks and the conditions that are on, each with its cross
    val tags: List<PanelMark> = emptyList(),
    val conditions: List<ConditionGroupItem> = emptyList(),
    val customs: List<CustomItem> = emptyList(),
    val conditionsOpen: Boolean = false,
    // the slots and spells as the "Я" tab has them, none for a character with no magic
    val magic: SpellsBlockState? = null,
    val spellsOpen: Boolean = false,
    val resources: List<CharacterResource> = emptyList(),
    val reactionAvailable: Boolean = true,
    val hpPad: SimpleHpPad? = null,
    val markSheet: MarkSheet? = null,
    val end: SimpleEnd = SimpleEnd.Closed,
    val toast: ToastMessage? = null,
    val dice: DiceSheetState? = null,
    val eventSink: (SimpleCombatEvent) -> Unit = {},
) : CircuitUiState

/** the keypad of "Урон" or "Лечение", [mode] names it */
data class SimpleHpPad(
    val mode: HitPointMode,
    val pad: HpPadState,
)

sealed interface SimpleCombatEvent : CircuitUiEvent {
    /** the marks, the conditions and the hit point keypad speak the language of the detailed fight */
    data class Round(
        val event: CombatRoundEvent,
    ) : SimpleCombatEvent

    data class Spells(
        val event: SpellsEvent,
    ) : SimpleCombatEvent

    data class HpOpened(
        val mode: HitPointMode,
    ) : SimpleCombatEvent

    data object ReactionToggled : SimpleCombatEvent

    data object SpellsToggled : SimpleCombatEvent

    data object ConditionsOpened : SimpleCombatEvent

    data object ConditionsClosed : SimpleCombatEvent

    data object NextRound : SimpleCombatEvent

    data object DiceOpened : SimpleCombatEvent

    data object PreviousRound : SimpleCombatEvent

    data object EndRequested : SimpleCombatEvent

    data object EndDismissed : SimpleCombatEvent

    data object SaveClicked : SimpleCombatEvent

    data object DeleteClicked : SimpleCombatEvent

    data object DeleteConfirmed : SimpleCombatEvent
}

/** where "Завершить бой" stands, its sheet with the two ways out or the question before the delete */
enum class SimpleEnd { Closed, Choosing, ConfirmingDelete }
