package com.lyrismet.incadent.feature.me.presentation

import com.lyrismet.incadent.core.dice.DiceRoll
import com.lyrismet.incadent.core.file.FileOrigin
import com.lyrismet.incadent.core.portrait.CropRect
import com.lyrismet.incadent.core.portrait.PhotoCropDraft
import com.lyrismet.incadent.domain.model.Photo
import com.lyrismet.incadent.feature.codex.domain.model.Ability
import com.lyrismet.incadent.feature.codex.domain.model.CharacterFeat
import com.lyrismet.incadent.feature.codex.domain.model.CharacterResource
import com.lyrismet.incadent.feature.codex.domain.model.CharacterSheet
import com.lyrismet.incadent.feature.codex.domain.model.CharacterVitals
import com.lyrismet.incadent.feature.codex.domain.model.CoinPurseChange
import com.lyrismet.incadent.feature.codex.domain.model.DamageState
import com.lyrismet.incadent.feature.codex.domain.model.DamageType
import com.lyrismet.incadent.feature.codex.domain.model.FifthEditionRules
import com.lyrismet.incadent.feature.codex.domain.model.PartyClass
import com.lyrismet.incadent.feature.codex.domain.model.Proficiency
import com.lyrismet.incadent.feature.codex.domain.model.ResourceTemplate
import com.lyrismet.incadent.feature.codex.domain.model.RestSummary
import com.lyrismet.incadent.feature.codex.domain.model.SheetAdjustment
import com.lyrismet.incadent.feature.codex.domain.model.Skill
import com.lyrismet.incadent.feature.codex.presentation.item.ItemEvent
import com.lyrismet.incadent.feature.codex.presentation.summary.NpcVulnerabilities
import com.lyrismet.incadent.feature.me.domain.AbilityStrip
import com.lyrismet.incadent.feature.me.domain.HeaderNumbers
import com.lyrismet.incadent.feature.me.domain.HitPointMode
import com.lyrismet.incadent.feature.me.domain.WalletPad
import com.lyrismet.incadent.feature.me.presentation.spells.SpellsBlockState
import com.lyrismet.incadent.feature.me.presentation.spells.SpellsEvent
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.Screen
import kotlinx.serialization.Serializable

internal const val DEFAULT_SCORE = 10

@Serializable
data object MeScreen : Screen

data class MeState(
    val content: MeContent,
    val eventSink: (MeEvent) -> Unit = {},
) : CircuitUiState

sealed interface MeContent {
    data object Loading : MeContent

    /** nobody of the party carries the "me" mark yet */
    data class Pick(
        val options: List<MePickOption>,
        val readOnly: Boolean,
        // the name typed for a new character, null while its sheet is closed
        val createName: String? = null,
    ) : MeContent

    data class Character(
        val character: MeCharacter,
    ) : MeContent
}

data class MePickOption(
    val id: Long,
    val name: String,
    val characterClass: String,
    val level: Int?,
)

/** the tabs under the header, the sheet is always there, spells unless the player hid them */
enum class MeTab { SHEET, SPELLS, RESOURCES, ITEMS }

/** the tiles under the hit points that explain themselves in a card on a press */
enum class MeTile { ARMOR_CLASS, INITIATIVE, SPEED, PROFICIENCY, PASSIVE_PERCEPTION }

data class MeCharacter(
    val id: Long,
    val name: String,
    val canLevelUp: Boolean,
    val portrait: Photo?,
    val characterClass: String,
    val subclass: String,
    val level: Int?,
    // two classes or more, empty while the character has one
    val classes: List<PartyClass> = emptyList(),
    val race: String,
    val fallen: Boolean,
    val vitals: CharacterVitals,
    val numbers: HeaderNumbers,
    val tab: MeTab,
    val tabs: List<MeTab>,
    val spellsHidden: Boolean,
    val sheet: MeSheetState,
    val spells: SpellsBlockState,
    val resources: List<CharacterResource>,
    val breakdown: MeBreakdown,
    val popover: MeTile?,
    // the last throw in the open initiative card
    val initiativeRoll: DiceRoll? = null,
    val overlay: MeOverlay?,
    val items: MeItems,
    // the title of the session going on now, null when none is
    val liveSessionTitle: String?,
    val menuOpen: Boolean,
    val readOnly: Boolean,
    // the picked or opened photo in the crop window, closed while null
    val photoCrop: PhotoCropDraft? = null,
)

/** what the explanation cards of the tiles list */
data class MeBreakdown(
    val level: Int,
    val dexterityBonus: Int?,
    val wisdomBonus: Int?,
    val perceptionProficiency: Proficiency,
    val initiativeAdjustment: Int,
    val passiveAdjustment: Int,
)

data class MeSheetState(
    // what the edit sheets start from
    val source: CharacterSheet,
    val filled: Boolean,
    val strips: List<AbilityStrip>,
    val searchOpen: Boolean,
    val query: String,
    val inspiration: Boolean,
    val languages: String,
    val background: String,
    val alignment: String,
    val personality: String,
    // the shields of the character, one record with the party card
    val shields: NpcVulnerabilities = NpcVulnerabilities(),
    val feats: List<CharacterFeat> = emptyList(),
    // the sheet to add or edit one feat, closed while null
    val featDraft: CharacterFeat? = null,
)

/** the free texts of the sheet and the things tab that are typed in place */
enum class MeText { LANGUAGES, PERSONALITY, NOTES }

/** what "to maximum" would do, [missing] is none while the [max] is not set */
data class HitPointsToMax(
    val max: Int?,
    val missing: Int?,
    val hasTemp: Boolean,
)

sealed interface MeOverlay {
    /** the hit point keypad, [result] is what the keys typed, [before] and [after] the hit points now and then */
    data class HitPoints(
        val mode: HitPointMode,
        val result: String,
        val before: Int,
        val after: Int,
        val canApply: Boolean,
        val toMax: HitPointsToMax?,
    ) : MeOverlay

    /** [sheet] is the working copy the edit changes, every number shown comes from it through the rules */
    data class AbilityEdit(
        val ability: Ability,
        val level: Int,
        val sheet: CharacterSheet,
    ) : MeOverlay {
        val score: Int get() = sheet.abilities[ability] ?: DEFAULT_SCORE
        val save: Boolean get() = ability in sheet.saves
        val bonus: Int get() = FifthEditionRules.abilityBonus(score)
        val saveBonus: Int get() = FifthEditionRules.saveBonus(sheet, ability, level) ?: bonus
    }

    data class SkillEdit(
        val skill: Skill,
        val level: Int,
        val sheet: CharacterSheet,
        val roll: DiceRoll? = null,
    ) : MeOverlay {
        val adjustment: Int get() = sheet.adjustment(skill)
        val bonus: Int? get() = FifthEditionRules.skillBonus(sheet, skill, level)
    }

    /** the throw of a saving throw, it edits nothing */
    data class Save(
        val ability: Ability,
        val bonus: Int?,
        val roll: DiceRoll? = null,
    ) : MeOverlay

    data class ArmorClass(
        val value: Int,
        val from: String,
    ) : MeOverlay

    data class Speed(
        val value: Int,
    ) : MeOverlay

    data class Adjustment(
        val target: SheetAdjustment,
        val value: Int,
        val note: String,
    ) : MeOverlay {
        companion object {
            fun of(
                sheet: CharacterSheet,
                target: SheetAdjustment,
            ) = Adjustment(target, sheet.adjustment(target), sheet.note(target))
        }
    }

    data class Fill(
        val draft: FillDraft,
    ) : MeOverlay

    data class EditCharacter(
        val draft: CharacterDraft,
    ) : MeOverlay

    /** [levels] taken from [from], each adds [gain] hit points typed by the player */
    data class LevelUp(
        val from: Int,
        val levels: Int,
        val gain: Int,
        val hasMax: Boolean,
        // the classes of a character with several and the levels each takes, [levels] is their sum
        val classes: List<PartyClass> = emptyList(),
        val added: List<Int> = emptyList(),
    ) : MeOverlay

    /** the slots per level, 0 for none */
    data class Slots(
        val maxima: Map<Int, Int>,
    ) : MeOverlay

    data class SpellAbility(
        val selected: Ability?,
    ) : MeOverlay

    /** [id] is 0 for a resource not stored yet */
    data class Resource(
        val id: Long,
        val name: String,
        val max: Int,
        val current: Int,
        val position: Int,
        val originId: String,
    ) : MeOverlay

    data object Templates : MeOverlay

    /** [summary] is what the rest would change, [log] is on only while a session is going on */
    data class Rest(
        val summary: RestSummary,
        val hasTemp: Boolean,
        val liveSessionTitle: String?,
        val log: Boolean,
    ) : MeOverlay

    /** the wallet keypad, [change] the purse before and after the typed amount */
    data class Wallet(
        val pad: WalletPad,
        val change: CoinPurseChange,
    ) : MeOverlay
}

/** the four steps of the first fill, every number is what the paper sheet says */
data class FillDraft(
    val step: Int = 1,
    val characterClass: String = "",
    val subclass: String = "",
    val level: Int = 1,
    val abilities: Map<Ability, Int> = Ability.entries.associateWith { DEFAULT_SCORE },
    val saves: Set<Ability> = emptySet(),
    val marks: Map<Skill, Proficiency> = emptyMap(),
    val hpMax: Int? = null,
    val armorClass: Int = 10,
    val speed: Int = 30,
    // the steps the player left with "skip", they write nothing
    val skipped: Set<Int> = emptySet(),
    // two classes or more with a level each, empty while the character has one class
    val classes: List<PartyClass> = emptyList(),
) {
    companion object {
        const val STEP_CLASS = 1
        const val STEP_ABILITIES = 2
        const val STEP_SKILLS = 3
        const val STEP_NUMBERS = 4
        const val LAST_STEP = STEP_NUMBERS
    }
}

data class CharacterDraft(
    val name: String,
    val characterClass: String,
    val subclass: String,
    val level: Int,
    val race: String,
    val background: String,
    val alignment: String,
    val hpBonusPerLevel: Int,
    // what the maximum is now and the bonus it was counted with, a changed bonus offers a catch up
    val hpMax: Int?,
    val storedBonus: Int,
    val applyCatchUp: Boolean = false,
    // two classes or more with a level each, empty while the character has one class
    val classes: List<PartyClass> = emptyList(),
) {
    val catchUp: Int? get() = hpMax?.let { (hpBonusPerLevel - storedBonus) * level }?.takeIf { it != 0 }

    /** what the maximum grows by when the player took the catch up */
    val catchUpGain: Int get() = if (applyCatchUp) catchUp ?: 0 else 0
}

sealed interface MeEvent : CircuitUiEvent {
    data class Picked(
        val id: Long,
    ) : MeEvent

    /** the file chosen under "import a character", the usual import opens for it */
    data class ImportPicked(
        val origin: FileOrigin,
    ) : MeEvent

    data object CreateClicked : MeEvent

    data class CreateNameChanged(
        val name: String,
    ) : MeEvent

    data object CreateDismissed : MeEvent

    /** a new character of this player, its sheet opens to be filled in */
    data object Created : MeEvent

    data class TabSelected(
        val tab: MeTab,
    ) : MeEvent

    data class Hp(
        val event: HitPointsEvent,
    ) : MeEvent

    data class DeathSaves(
        val event: DeathSavesEvent,
    ) : MeEvent

    data class TileTapped(
        val tile: MeTile,
    ) : MeEvent

    data object PopoverClosed : MeEvent

    data object AdjustmentRequested : MeEvent

    data object InitiativeRolled : MeEvent

    data class Sheet(
        val event: SheetEvent,
    ) : MeEvent

    data class Overlay(
        val event: OverlayEvent,
    ) : MeEvent

    data class Counters(
        val event: CounterEvent,
    ) : MeEvent

    data class Spells(
        val event: SpellsEvent,
    ) : MeEvent

    data object MenuToggled : MeEvent

    data class Menu(
        val action: MenuAction,
    ) : MeEvent

    data class Rest(
        val event: RestEvent,
    ) : MeEvent

    data class Wallet(
        val event: WalletEvent,
    ) : MeEvent

    /** the item sheet of the things tab, the same events as in the codex */
    data class Items(
        val event: ItemEvent,
    ) : MeEvent

    data class Feats(
        val event: FeatEvent,
    ) : MeEvent

    data class Portrait(
        val event: PortraitEvent,
    ) : MeEvent

    data class ItemStepped(
        val id: Long,
        val delta: Int,
    ) : MeEvent

    data class ItemDeleted(
        val id: Long,
    ) : MeEvent
}

sealed interface HitPointsEvent {
    data object Opened : HitPointsEvent

    data class ModeChanged(
        val mode: HitPointMode,
    ) : HitPointsEvent

    data class Digit(
        val digit: Int,
    ) : HitPointsEvent

    data object Backspace : HitPointsEvent

    data object Cleared : HitPointsEvent

    data object Applied : HitPointsEvent

    data object HealedToMax : HitPointsEvent

    data object Closed : HitPointsEvent
}

sealed interface DeathSavesEvent {
    data class SuccessDot(
        val index: Int,
    ) : DeathSavesEvent

    data class FailureDot(
        val index: Int,
    ) : DeathSavesEvent

    data object SuccessAdded : DeathSavesEvent

    data object FailureAdded : DeathSavesEvent

    data object FailureRemoved : DeathSavesEvent

    data object MarkedFallen : DeathSavesEvent
}

sealed interface SheetEvent {
    data class AbilityTapped(
        val ability: Ability,
    ) : SheetEvent

    data class SaveToggled(
        val ability: Ability,
    ) : SheetEvent

    data class SaveTapped(
        val ability: Ability,
    ) : SheetEvent

    data class SkillMarkTapped(
        val skill: Skill,
    ) : SheetEvent

    data class SkillTapped(
        val skill: Skill,
    ) : SheetEvent

    data object InspirationToggled : SheetEvent

    data object SearchToggled : SheetEvent

    data class QueryChanged(
        val query: String,
    ) : SheetEvent

    data class TextChanged(
        val text: MeText,
        val value: String,
    ) : SheetEvent

    data class ShieldChanged(
        val type: DamageType,
        val state: DamageState?,
    ) : SheetEvent

    data class FactsChanged(
        val facts: List<String>,
    ) : SheetEvent

    data object FillRequested : SheetEvent

    data object AboutTapped : SheetEvent
}

sealed interface CounterEvent {
    /** a press on the cell at [index] of the counter [id], a slot level or a resource */
    data class CellPressed(
        val id: Long,
        val index: Int,
    ) : CounterEvent

    data class PipHeld(
        val id: Long,
    ) : CounterEvent

    data object ResourceAdded : CounterEvent

    data object TemplatesRequested : CounterEvent

    data class TemplateChosen(
        val template: ResourceTemplate,
        val name: String,
    ) : CounterEvent

    data object ResourceDeleted : CounterEvent

    data object SlotsRequested : CounterEvent

    data object SpellAbilityRequested : CounterEvent

    data class SpellAdjustmentRequested(
        val target: SheetAdjustment,
    ) : CounterEvent

    data object SpellsHidden : CounterEvent

    data class SpellAbilityChosen(
        val ability: Ability?,
    ) : CounterEvent
}

sealed interface OverlayEvent {
    data object Closed : OverlayEvent

    data object Applied : OverlayEvent

    data class NumberStepped(
        val delta: Int,
    ) : OverlayEvent

    data class BonusStepped(
        val delta: Int,
    ) : OverlayEvent

    data object CatchUpToggled : OverlayEvent

    data class LevelsStepped(
        val delta: Int,
    ) : OverlayEvent

    data class ClassLevelsStepped(
        val index: Int,
        val delta: Int,
    ) : OverlayEvent

    /** the whole class list changed in the class sheet, the class, subclass and level fields follow it */
    data class ClassesChanged(
        val classes: List<PartyClass>,
    ) : OverlayEvent

    data class TextChanged(
        val field: OverlayField,
        val value: String,
    ) : OverlayEvent

    data object SaveToggled : OverlayEvent

    /** a d20 with the bonus of the open sheet */
    data object Rolled : OverlayEvent

    data object AdjustmentCleared : OverlayEvent

    data class FillAbilityStepped(
        val ability: Ability,
        val delta: Int,
    ) : OverlayEvent

    data class FillSaveToggled(
        val ability: Ability,
    ) : OverlayEvent

    data class FillSkillTapped(
        val skill: Skill,
    ) : OverlayEvent

    data class FillHpMaxChanged(
        val value: Int?,
    ) : OverlayEvent

    data class FillArmorClassStepped(
        val delta: Int,
    ) : OverlayEvent

    data class FillSpeedStepped(
        val delta: Int,
    ) : OverlayEvent

    data object FillNext : OverlayEvent

    data object FillSkip : OverlayEvent

    data object FillBack : OverlayEvent

    data class SlotStepped(
        val level: Int,
        val delta: Int,
    ) : OverlayEvent
}

/** the typed fields of the sheets, the number sheets use [OverlayEvent.NumberStepped] */
enum class OverlayField {
    ARMOR_CLASS_FROM,
    ADJUSTMENT_NOTE,
    CLASS,
    SUBCLASS,
    NAME,
    RACE,
    BACKGROUND,
    ALIGNMENT,
    RESOURCE_NAME,
}

/** the items of the "⋯" menu, one that [writes] nothing stays in an archived campaign */
enum class MenuAction(
    val writes: Boolean = true,
) {
    EDIT,
    LEVEL_UP,
    FILL,
    TOGGLE_SPELLS,
    SAVE_TO_FILE(writes = false),
    IMPORT,
    NOT_MINE,
}

sealed interface PortraitEvent {
    /** the raw picked image, the presenter shrinks it and opens the crop window */
    class Picked(
        val bytes: ByteArray,
    ) : PortraitEvent

    data object RecropRequested : PortraitEvent

    data class CropConfirmed(
        val crop: CropRect,
    ) : PortraitEvent

    data object CropCancelled : PortraitEvent

    data object Removed : PortraitEvent
}
