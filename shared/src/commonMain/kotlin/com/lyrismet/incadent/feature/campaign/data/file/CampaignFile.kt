package com.lyrismet.incadent.feature.campaign.data.file

import com.lyrismet.incadent.feature.campaign.domain.model.ExchangeKind
import com.lyrismet.incadent.feature.campaign.domain.model.ExportMode
import com.lyrismet.incadent.feature.codex.domain.model.Ability
import com.lyrismet.incadent.feature.codex.domain.model.Coin
import com.lyrismet.incadent.feature.codex.domain.model.CreatureType
import com.lyrismet.incadent.feature.codex.domain.model.DamageType
import com.lyrismet.incadent.feature.codex.domain.model.NpcLifeState
import com.lyrismet.incadent.feature.codex.domain.model.NpcStatus
import com.lyrismet.incadent.feature.codex.domain.model.PartyPresence
import com.lyrismet.incadent.feature.codex.domain.model.QuestStatus
import com.lyrismet.incadent.feature.codex.domain.model.SheetAdjustment
import com.lyrismet.incadent.feature.codex.domain.model.Skill
import com.lyrismet.incadent.feature.combat.domain.damage.HitScale
import com.lyrismet.incadent.feature.combat.domain.model.CombatCondition
import com.lyrismet.incadent.feature.combat.domain.model.CombatEventKind
import com.lyrismet.incadent.feature.combat.domain.model.CombatMode
import com.lyrismet.incadent.feature.combat.domain.model.CombatOutcome
import com.lyrismet.incadent.feature.combat.domain.model.CombatPhase
import com.lyrismet.incadent.feature.combat.domain.model.CombatSide
import com.lyrismet.incadent.feature.combat.domain.model.CombatStance
import com.lyrismet.incadent.feature.combat.domain.model.CombatState
import com.lyrismet.incadent.feature.combat.domain.model.HitEffect
import com.lyrismet.incadent.feature.combat.domain.model.MarkKind
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

const val FILE_FORMAT = "incadent"

// 2 added the saved fights, 3 the origin ids, 4 the export mode, a file of an older version reads as a friend copy
// 5 added the items, 6 the character sheet, the counters and the vitals of a personal copy
// 7 added the fight that is under way
// 8 added the downtimes, the made up conditions, the marks of a fighter and its vulnerabilities and facts
// and the level up hit point numbers of a character
// 9 added the facts of a species and of an npc
// 10 added the simple fight, its mode and the hit points and slots it began with
const val FILE_VERSION = 10

/** the first line of a file, what the preview shows is read from here before anything else */
@Serializable
data class FileHeader(
    @SerialName("format") val mark: String,
    val version: Int,
    val name: String = "",
    val withPhotos: Boolean = false,
    val records: Int = 0,
    val sessions: Int = 0,
    val originId: String? = null,
    val mode: ExportMode = ExportMode.FRIEND,
    // a friend copy leaves the notes about the party out unless asked, a file without the flag carries them
    val partyNotes: Boolean = true,
)

/**
 * one line of a file after the header - ids are the file's own numbers, one range per kind, never database ids,
 * and a record only points at ones written above it
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
sealed interface FileRecord {
    @Serializable
    @SerialName("species")
    data class Species(
        val id: Long,
        val name: String,
        val creatureType: CreatureType,
        @JsonNames("damage")
        val vulnerabilities: String = "",
        val notes: String = "",
        val hitPoints: Int? = null,
        val originId: String? = null,
        // the player's own type by name, a file made before them has none
        val customType: String? = null,
        // what is known of the kind, one fact to a line
        val facts: String = "",
    ) : FileRecord

    @Serializable
    @SerialName("place")
    data class Place(
        val id: Long,
        val name: String,
        val description: String = "",
        val parentId: Long? = null,
        val originId: String? = null,
    ) : FileRecord

    @Serializable
    @SerialName("npc")
    data class Npc(
        val id: Long,
        val name: String,
        val status: NpcStatus,
        val description: String = "",
        val race: String = "",
        val lifeState: NpcLifeState = NpcLifeState.ALIVE,
        val nicknames: String = "",
        val speciesId: Long? = null,
        val vulnerabilities: String = "",
        val placeIds: List<Long> = emptyList(),
        val originId: String? = null,
        val characterClass: String = "",
        val subclass: String = "",
        val facts: String = "",
    ) : FileRecord

    @Serializable
    @SerialName("quest")
    data class Quest(
        val id: Long,
        val title: String,
        val status: QuestStatus,
        val reward: String = "",
        val giverNpcId: Long? = null,
        val placeId: Long? = null,
        val description: String = "",
        val originId: String? = null,
    ) : FileRecord

    @Serializable
    @SerialName("party")
    data class Party(
        val id: Long,
        val name: String,
        val characterClass: String = "",
        val race: String = "",
        val level: Int? = null,
        val playerName: String = "",
        val isPlayerCharacter: Boolean = false,
        val presence: PartyPresence = PartyPresence.IN,
        val hpMax: Int? = null,
        val hpCurrent: Int? = null,
        val description: String = "",
        val fallen: Boolean = false,
        val originId: String? = null,
        val subclass: String = "",
        // the shields of the character in the format of an npc's
        val vulnerabilities: String = "",
        // the numbers beside the hit points, a personal copy only
        val tempHp: Int = 0,
        val armorClass: Int? = null,
        val armorClassFrom: String = "",
        val deathSuccesses: Int = 0,
        val deathFailures: Int = 0,
        // the maximum is a guess after a level up, and the hit points a level adds on top of the die
        val hpMaxApprox: Boolean = false,
        val hpBonusPerLevel: Int = 0,
        val lastLevelGain: Int? = null,
        // the classes of a multiclass character as the column stores them, empty for a single class
        val classes: String = "",
    ) : FileRecord

    /** the sheet of a party member of a personal copy, the wallet is part of it */
    @Serializable
    @SerialName("sheet")
    data class Sheet(
        val partyId: Long,
        val abilities: Map<Ability, Int> = emptyMap(),
        val saves: Set<Ability> = emptySet(),
        val skillMarks: Map<Skill, Int> = emptyMap(),
        val skillAdjustments: Map<Skill, Int> = emptyMap(),
        val initiativeAdjustment: Int = 0,
        val passivePerceptionAdjustment: Int = 0,
        val spellDcAdjustment: Int = 0,
        val spellAttackAdjustment: Int = 0,
        val skillNotes: Map<Skill, String> = emptyMap(),
        val adjustmentNotes: Map<SheetAdjustment, String> = emptyMap(),
        val spellAbility: Ability? = null,
        val speed: Int? = null,
        val inspiration: Boolean = false,
        val spellsHidden: Boolean = false,
        val background: String = "",
        val alignment: String = "",
        val personality: String = "",
        val languages: String = "",
        val features: String = "",
        val notes: String = "",
        val platinum: Int = 0,
        val gold: Int = 0,
        val electrum: Int = 0,
        val silver: Int = 0,
        val copper: Int = 0,
        val originId: String? = null,
    ) : FileRecord

    /** a counter or a spell slot level of a party member of a personal copy */
    @Serializable
    @SerialName("resource")
    data class Resource(
        val partyId: Long,
        val name: String,
        val max: Int = 1,
        val current: Int = 0,
        val slotLevel: Int? = null,
        val position: Int = 0,
        val originId: String? = null,
    ) : FileRecord

    /** a spell of a party member of a personal copy, with the free casts left and the rest that brings them back */
    @Serializable
    @SerialName("spell")
    data class Spell(
        val partyId: Long,
        val name: String,
        val level: Int = 0,
        val school: String = "",
        val castingTime: String = "",
        val range: String = "",
        val verbal: Boolean = false,
        val somatic: Boolean = false,
        val hasMaterial: Boolean = false,
        val material: String = "",
        val duration: String = "",
        val concentration: Boolean = false,
        val ritual: Boolean = false,
        val text: String = "",
        val freeMax: Int = 0,
        val freeLeft: Int = 0,
        val position: Int = 0,
        val originId: String? = null,
        val castKind: String = "",
        val durationUnit: String = "NONE",
        val durationValue: Int = 0,
        val damage: String = "",
        val projectiles: Int = 1,
        val growth: String = "",
    ) : FileRecord

    /** a feat of a party member of a personal copy */
    @Serializable
    @SerialName("feat")
    data class Feat(
        val partyId: Long,
        val name: String,
        val source: String = "",
        val description: String = "",
        val position: Int = 0,
        val originId: String? = null,
    ) : FileRecord

    /** a thing somebody carries, [ownerKind] and [ownerId] are the file's own id of the party member, npc or place */
    @Serializable
    @SerialName("item")
    data class Item(
        val id: Long,
        val name: String,
        val quantity: Int = 1,
        val price: Int? = null,
        val coin: Coin = Coin.GOLD,
        val ownerKind: ExchangeKind? = null,
        val ownerId: Long? = null,
        val notes: String = "",
        val originId: String? = null,
        // on the body of the one who carries it, a file made before has none
        val worn: Boolean = false,
    ) : FileRecord

    @Serializable
    @SerialName("tag")
    data class Tag(
        val name: String,
    ) : FileRecord

    @Serializable
    @SerialName("phrase")
    data class Phrase(
        val text: String,
    ) : FileRecord

    @Serializable
    @SerialName("session")
    data class Session(
        val id: Long,
        val title: String,
        val date: LocalDateTime,
        val endedAt: LocalDateTime? = null,
        val createdAt: Long = 0,
        val tags: List<String> = emptyList(),
        val originId: String? = null,
    ) : FileRecord

    @Serializable
    @SerialName("entry")
    data class Entry(
        val sessionId: Long,
        val createdAt: LocalDateTime,
        val body: String,
        val edited: Boolean = false,
        val mentionCheck: Boolean = false,
        val originId: String? = null,
    ) : FileRecord

    /** what the party did after [sessionId], the sheet links stay only in a personal copy that took the sheet */
    @Serializable
    @SerialName("downtime")
    data class Downtime(
        val sessionId: Long,
        val shortText: String = "",
        val longText: String = "",
        val gainedText: String = "",
        val goldDelta: Int = 0,
        val loot: List<Loot> = emptyList(),
        val appliedPartyId: Long? = null,
        val appliedGold: Int = 0,
        val originId: String? = null,
    ) : FileRecord {
        @Serializable
        data class Loot(
            val name: String,
            val quantity: Int = 1,
            val itemId: Long? = null,
        )
    }

    /** a state the master made up, every fight of the campaign offers it */
    @Serializable
    @SerialName("condition")
    data class Condition(
        val name: String,
    ) : FileRecord

    /**
     * a fight saved to [sessionId], its fighters, blows and species observations follow below the notes.
     * A fight that is not over has no outcome to speak of and may have no session yet.
     */
    @Serializable
    @SerialName("combat")
    data class Combat(
        val id: Long,
        val sessionId: Long?,
        val outcome: CombatOutcome,
        val phase: CombatPhase = CombatPhase.FINISHED,
        val startedAt: LocalDateTime,
        val finishedAt: LocalDateTime? = null,
        val rounds: Int = 1,
        val turn: Int = 0,
        val originId: String? = null,
        // an older file has only detailed fights, a simple one is finished without an outcome
        val mode: CombatMode = CombatMode.DETAILED,
        val hpStart: Int? = null,
        val slotsStart: Int? = null,
    ) : FightRecord

    /** a participant of one fight, [id] is its number in that fight, the links are the file's ids or none */
    @Serializable
    @SerialName("fighter")
    data class Fighter(
        val combatId: Long,
        val id: Long,
        val name: String,
        val side: CombatSide,
        val npcId: Long? = null,
        val speciesId: Long? = null,
        val partyId: Long? = null,
        val enteredWhole: Boolean = true,
        val state: CombatState = CombatState.WHOLE,
        val joinedRound: Int = 1,
        val deathSuccesses: Int = 0,
        val deathFailures: Int = 0,
        val tempHp: Int = 0,
        val stance: CombatStance = CombatStance.ENEMY,
        val captured: Boolean = false,
        val dead: Boolean = false,
        val conditions: List<CombatCondition> = emptyList(),
        val note: String = "",
        val hpCurrent: Int? = null,
        val hpMax: Int? = null,
        val turnOrder: Int? = null,
        val reactionAvailable: Boolean = true,
        val role: String = "",
        val isLabel: Boolean = false,
        val vulnerabilities: String = "",
        val facts: String = "",
    ) : FightRecord

    /** a lasting spell, a fact or a made up state on a fighter, [fighterId] is its number in that fight */
    @Serializable
    @SerialName("mark")
    data class Mark(
        val combatId: Long,
        val fighterId: Long,
        val kind: MarkKind,
        val text: String,
        val roundsLeft: Int? = null,
        val startedRound: Int = 1,
    ) : FightRecord

    /** one event of a fight, the source and the target are fighter numbers of that fight */
    @Serializable
    @SerialName("blow")
    data class Blow(
        val combatId: Long,
        val round: Int,
        val kind: CombatEventKind,
        val sourceId: Long? = null,
        val targetId: Long,
        val amount: Int = 0,
        val damageType: DamageType? = null,
        val effect: HitEffect = HitEffect.FULL,
        val state: CombatState? = null,
        val detail: String? = null,
        val turn: Int = 0,
        val hit: Int = 0,
        val raw: Int = 0,
        val scale: HitScale = HitScale.ONE,
    ) : FightRecord

    /** what a fight taught about the hit points of a species */
    @Serializable
    @SerialName("observation")
    data class Observation(
        val combatId: Long,
        val speciesId: Long,
        val damage: Int,
        val died: Boolean,
    ) : FightRecord

    /** the main picture of one record, base64 of the stored jpeg, the thumbnail is made again on import */
    @Serializable
    @SerialName("photo")
    data class Photo(
        val owner: PhotoOwner,
        val ownerId: Long,
        val data: String,
    ) : FileRecord
}

/** the records of a saved fight, they sit below the notes and point at the fight's own numbers */
@Serializable
sealed interface FightRecord : FileRecord

@Serializable
enum class PhotoOwner { SPECIES, PLACE, NPC, PARTY, ITEM }
