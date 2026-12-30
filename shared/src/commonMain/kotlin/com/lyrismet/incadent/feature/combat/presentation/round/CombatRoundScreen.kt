package com.lyrismet.incadent.feature.combat.presentation.round

import com.lyrismet.incadent.core.dice.DiceSheetState
import com.lyrismet.incadent.core.toast.ToastMessage
import com.lyrismet.incadent.domain.model.EntityKind
import com.lyrismet.incadent.feature.codex.domain.grouping.FactDraft
import com.lyrismet.incadent.feature.codex.domain.model.DamageState
import com.lyrismet.incadent.feature.codex.domain.model.DamageType
import com.lyrismet.incadent.feature.codex.presentation.form.ClassSelectState
import com.lyrismet.incadent.feature.codex.presentation.form.CodexEntryFormEvent
import com.lyrismet.incadent.feature.codex.presentation.form.CodexEntryFormState
import com.lyrismet.incadent.feature.combat.domain.model.CombatCondition
import com.lyrismet.incadent.feature.combat.domain.model.CombatStance
import com.lyrismet.incadent.feature.combat.domain.model.ConditionGroup
import com.lyrismet.incadent.feature.combat.domain.round.NameChoice
import com.lyrismet.incadent.feature.combat.domain.round.RoleParts
import com.lyrismet.incadent.feature.combat.presentation.prep.CombatPrepEvent
import com.lyrismet.incadent.feature.combat.presentation.prep.FoeSearchState
import com.lyrismet.incadent.feature.combat.presentation.prep.HpPadState
import com.lyrismet.incadent.feature.me.presentation.spells.SpellsBlockState
import com.lyrismet.incadent.feature.me.presentation.spells.SpellsEvent
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.Screen
import kotlinx.serialization.Serializable

@Serializable
data class CombatRoundScreen(
    val combatId: Long,
) : Screen

enum class PanelTab { ACTIONS, CONDITIONS, MAGIC, MORE }

/** who a row belongs to, the dot and the label take their colour from it */
enum class RowSide { PARTY, ALLY, ENEMY, NEUTRAL, FRIEND, FLED }

enum class EndKind { FINISH, STOP }

enum class SaveKind { SUCCESS, FAILURE }

enum class WoundTone { WHOLE, WOUNDED, BLOODIED, BARELY, DOWN, DYING, DEAD }

enum class HpLevel { HIGH, MID, LOW, ZERO }

/** the tint of a small chip under a name: a condition of its group, or what the participant became */
enum class ChipKind {
    CAPTURED,
    NEUTRAL,
    FRIEND,
    FLED,
    RESTRAINT,
    WEAKENING,
    EFFECT,
    SPELL,
    MARK,
    MARK_LAST,
    MARK_EXPIRED,
}

data class CombatRoundState(
    // the fight has not arrived yet
    val isLoading: Boolean = true,
    val round: Int = 1,
    val canGoBack: Boolean = false,
    val currentName: String = "",
    // the place of the one who moves, "?1" while it is a temporary one
    val currentBadge: String = "",
    val currentPending: Boolean = false,
    val hostile: String = "",
    val allClear: Boolean = false,
    val rows: List<RoundRow> = emptyList(),
    // nobody was named, the title of the queue says so
    val queueUnnamed: Boolean = false,
    // the queue is being edited: the rows have a handle and a tap on a tile moves the turn
    val queueEditing: Boolean = false,
    val panel: RoundPanel? = null,
    val tab: PanelTab = PanelTab.ACTIONS,
    val menuOpen: Boolean = false,
    val search: FoeSearchState? = null,
    val hpPad: HpPadState? = null,
    val calc: CalcState? = null,
    val summary: SummaryState? = null,
    // the damage of the current round for the header button, none while nothing was dealt in the fight
    val roundDamage: RoundDamage? = null,
    // the codex form of a reinforcement made on the spot, [formKinds] are the types it offers
    val entryForm: CodexEntryFormState? = null,
    val formKinds: List<EntityKind> = emptyList(),
    val promotion: PromotionSheet? = null,
    // the class sheet that sets the role of a participant that is only in the fight
    val classSheet: ClassSelectState? = null,
    val markSheet: MarkSheet? = null,
    val featuresSheet: FeaturesSheet? = null,
    val linkSheet: LinkSheet? = null,
    val toast: ToastMessage? = null,
    val dice: DiceSheetState? = null,
    val eventSink: (CombatRoundEvent) -> Unit = {},
) : CircuitUiState

data class RoundDamage(
    val current: String?,
)

data class RoundRow(
    val id: Long,
    val badge: String,
    // the place is a temporary one ("?N"), its tile is dashed and a tap on it opens the edit
    val pending: Boolean,
    val current: Boolean,
    val selected: Boolean,
    val name: String,
    val struck: Boolean,
    val role: RoleParts,
    // what the fight adds to the role, a reinforcement says so
    val roleTail: String,
    // set instead of the role while there is none to tell, shown dim and slanted
    val roleHint: String?,
    // the participant is the player's own character
    val own: Boolean,
    val link: RowLink,
    val side: RowSide,
    // the damage taken on the current turn
    val lastHit: String?,
    val hp: RowHp?,
    val wound: RowWound?,
    // under the right column: the estimate of what is left, or what was taken
    val caption: String,
    val chips: List<RowChip>,
    val dimmed: Boolean,
    val reaction: RowReaction?,
)

enum class RowLink { CODEX, BATTLE_ONLY, NONE }

data class RowHp(
    val current: String,
    val max: String,
    val temp: Int,
    val ratio: Float,
    val level: HpLevel,
)

data class RowWound(
    val label: String,
    val tone: WoundTone,
    // how much of the five bars is filled, 0 to 1 along the same scale as the panel's slider
    val fill: Float,
    val successes: Int?,
    val failures: Int?,
)

data class RowChip(
    val label: String,
    val kind: ChipKind,
)

data class RowReaction(
    val available: Boolean,
    // a reaction that can be spent while an enemy moves
    val pulsing: Boolean,
    val label: String,
)

data class RoundPanel(
    val id: Long,
    val name: String,
    val sideLabel: String,
    // the class line under the name, empty when none is known
    val roleLine: String,
    val link: RowLink,
    val side: RowSide,
    val hp: PanelHp?,
    val wound: PanelWound?,
    val scale: PanelScale?,
    // the number typed by hand for an ally whose hit points were not known, null for everyone else
    val typed: String?,
    val saves: SavesState?,
    val down: DownState?,
    val died: Boolean,
    val conditions: List<ConditionGroupItem>,
    val features: FeaturesBlock?,
    val tags: List<PanelMark>,
    val customs: List<CustomItem>,
    val more: PanelMore,
    // the calculator modes this participant can take, a guessed one has no temporary hit points
    val calcModes: List<CalcMode>,
    // the spells of the player's own character, null for everyone else and for a character with no magic
    val magic: SpellsBlockState? = null,
)

data class PanelHp(
    val current: String,
    val max: String,
    val caption: String,
)

data class PanelWound(
    val label: String,
    val tone: WoundTone,
    val source: String,
)

/** the scale of how many hit points a guessed participant has left, [thumb] is its place in permille */
data class PanelScale(
    val thumb: Int?,
    val words: List<ScaleWord>,
    // what was typed by hand, none while nothing was
    val exact: String?,
)

data class ScaleWord(
    val label: String,
    val permille: Int,
    val near: Boolean,
)

data class SavesState(
    val successes: Int,
    val failures: Int,
)

data class DownState(
    val canStandUp: Boolean,
    val canCapture: Boolean,
    val captured: Boolean,
    val canDie: Boolean,
)

data class ConditionGroupItem(
    val group: ConditionGroup,
    val title: String,
    val items: List<ConditionItem>,
)

data class ConditionItem(
    val condition: CombatCondition,
    val label: String,
    val on: Boolean,
)

data class PanelMore(
    val stances: List<StanceOption>?,
    val note: String,
    val notePlaceholder: String,
    // set for a participant that can still be given a name of the codex
    val naming: NamingState?,
    val identity: IdentityState?,
)

data class StanceOption(
    val stance: CombatStance,
    val label: String,
    val selected: Boolean,
)

sealed interface CombatRoundEvent : CircuitUiEvent {
    /** the edit of the order of turns */
    sealed interface QueueEvent : CombatRoundEvent

    data class Calc(
        val event: CalcEvent,
    ) : CombatRoundEvent

    data class Spells(
        val event: SpellsEvent,
    ) : CombatRoundEvent

    data class Summary(
        val event: SummaryEvent,
    ) : CombatRoundEvent

    /** the sheet that brings reinforcements is the same one the preparation uses */
    data class Search(
        val event: CombatPrepEvent.SearchEvent,
    ) : CombatRoundEvent

    data class EntryForm(
        val event: CodexEntryFormEvent,
    ) : CombatRoundEvent

    data class RowTapped(
        val id: Long,
    ) : CombatRoundEvent

    /** the panel was swiped down */
    data object PanelDismissed : CombatRoundEvent

    data class TabSelected(
        val tab: PanelTab,
    ) : CombatRoundEvent

    data class ReactionToggled(
        val id: Long,
    ) : CombatRoundEvent

    /** the name in the header of the panel was pressed */
    data object NameTapped : CombatRoundEvent

    data class RenameChanged(
        val text: String,
    ) : CombatRoundEvent

    data object RenameConfirmed : CombatRoundEvent

    /** the typed name is one a record of the codex has, the two become one */
    data object MergeConfirmed : CombatRoundEvent

    data object ClassOpened : CombatRoundEvent

    data class ClassChosen(
        val characterClass: String,
        val subclass: String,
    ) : CombatRoundEvent

    data object ClassClosed : CombatRoundEvent

    data object LinkOpened : CombatRoundEvent

    /** opens the codex record the chosen participant is tied to */
    data object CodexOpened : CombatRoundEvent

    data object LinkClosed : CombatRoundEvent

    data class LinkPicked(
        val npcId: Long,
        val name: String,
    ) : CombatRoundEvent

    data class NameChanged(
        val text: String,
    ) : CombatRoundEvent

    data class NameChosen(
        val choice: NameChoice,
    ) : CombatRoundEvent

    data object PromotionConfirmed : CombatRoundEvent

    data object PromotionRejected : CombatRoundEvent

    data class VulnerabilityChanged(
        val type: DamageType,
        val state: DamageState,
    ) : CombatRoundEvent

    data object NextTurn : CombatRoundEvent

    data object PreviousTurn : CombatRoundEvent

    data object MenuToggled : CombatRoundEvent

    data class EndRequested(
        val kind: EndKind,
    ) : CombatRoundEvent

    data class ReinforcementOpened(
        val ally: Boolean,
    ) : CombatRoundEvent

    data class ScalePicked(
        val permille: Int,
    ) : CombatRoundEvent

    data class ExactReset(
        val dropMax: Boolean,
    ) : CombatRoundEvent

    data object StandUp : CombatRoundEvent

    data object CaptureToggled : CombatRoundEvent

    data object DiedToggled : CombatRoundEvent

    data class SaveToggled(
        val kind: SaveKind,
        val index: Int,
    ) : CombatRoundEvent

    data class ConditionToggled(
        val condition: CombatCondition,
    ) : CombatRoundEvent

    data class StanceSelected(
        val stance: CombatStance,
    ) : CombatRoundEvent

    // names its participant, a save that waits for the typing to pause may arrive after another one is chosen
    data class NoteChanged(
        val memberId: Long,
        val note: String,
    ) : CombatRoundEvent

    data object RemoveClicked : CombatRoundEvent

    data object DiceOpened : CombatRoundEvent

    /** the block and the sheet of the features, the shields and the facts, of the chosen participant */
    sealed interface FeaturesEvent : CombatRoundEvent

    /** [fact] is the chip the sheet was opened from, its text goes to the field */
    data class FeaturesOpened(
        val fact: String? = null,
    ) : FeaturesEvent

    data class FactDraftChanged(
        val draft: FactDraft,
    ) : FeaturesEvent

    data object FeaturesClosed : FeaturesEvent

    /** the editing of the shields in the block begins and ends, the end offers one undo for all of it */
    data object ShieldsEditStarted : FeaturesEvent

    data object ShieldsEditDone : FeaturesEvent

    /** a tap on a shield of the block, the state of its type goes on by one */
    data class ShieldTapped(
        val type: DamageType,
    ) : FeaturesEvent

    data object FactSaved : FeaturesEvent

    data class FactRemoved(
        val fact: String,
    ) : FeaturesEvent

    /** the sheet and the list of marks of the chosen participant */
    sealed interface MarkEvent : CombatRoundEvent

    data class MarkSheetOpened(
        val custom: Boolean = false,
        val concentration: Boolean = false,
    ) : MarkEvent

    data class MarkTextChanged(
        val text: String,
    ) : MarkEvent

    data object MarkConcentrationToggled : MarkEvent

    data class MarkRoundsChanged(
        val text: String,
    ) : MarkEvent

    data object MarkSheetClosed : MarkEvent

    data object MarkConfirmed : MarkEvent

    data class MarkRemoved(
        val id: Long,
    ) : MarkEvent

    data class CustomToggled(
        val name: String,
    ) : MarkEvent

    data object SetHpOpened : CombatRoundEvent

    data class HpDigit(
        val digit: Int,
    ) : CombatRoundEvent

    data object HpBackspace : CombatRoundEvent

    data object HpPlus : CombatRoundEvent

    data object HpCleared : CombatRoundEvent

    data object HpApplied : CombatRoundEvent

    data object HpPadClosed : CombatRoundEvent

    data object QueueEditStarted : QueueEvent

    data object QueueEditFinished : QueueEvent

    /** the dragged participant was dropped on the place [toIndex] of the list */
    data class QueueMoved(
        val id: Long,
        val toIndex: Int,
    ) : QueueEvent

    data class QueueTileTapped(
        val id: Long,
    ) : QueueEvent
}
