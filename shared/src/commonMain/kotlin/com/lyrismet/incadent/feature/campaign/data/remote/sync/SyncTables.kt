package com.lyrismet.incadent.feature.campaign.data.remote.sync

import com.lyrismet.incadent.domain.model.EntityKind

/** the link rows of a record kept as one field of its document, the keys of the other side joined by commas */
internal data class SyncLinks(
    val field: String,
    val table: String,
    val ownColumn: String,
    val otherColumn: String,
    val otherTable: String,
)

/** one shared table and its collection, every column travels but photos and the ones named here (SyncColumnsTest) */
internal data class SyncTable(
    val collection: String,
    val table: String,
    // columns that stay on the device
    val localOnly: Set<String> = emptySet(),
    // a column holding the id of a row in another synced table travels as that row's key
    val refs: Map<String, String> = emptyMap(),
    // numbers that two players change at once, added on the server instead of overwritten
    val counters: Set<String> = emptySet(),
    val links: SyncLinks? = null,
    // the rows belong to a session of the campaign, not to the campaign itself
    val inSession: Boolean = false,
    // the rows carry who edited them last, a session does not
    val tracksEditor: Boolean = true,
    // clock times of the device that travel as moments in UTC
    val moments: Set<String> = emptySet(),
    // a table without a soft delete flag, a row deleted here travels as a document marked deleted
    val hardDelete: Boolean = false,
    // a column the table keeps unique, two copies of the same row made apart settle on the smaller key
    val unique: String? = null,
    // an id column whose table is named by a kind column, the owner of an item
    val kindRef: KindRef? = null,
)

/** a reference whose target table depends on the value of [kindColumn], an `EntityKind` name */
internal data class KindRef(
    val idColumn: String,
    val kindColumn: String,
)

// the key, the owner and what one device keeps for itself never travel
internal val ALWAYS_LOCAL =
    setOf("id", "campaign_id", "origin_id", PREVIOUS_FIELDS, NOTE_PREVIOUS_BODY, "mention_check")

internal const val NOTE_TABLE = "session_entry"
internal const val NOTE_BODY = "body"
internal const val NOTE_PREVIOUS_BODY = "previous_body"
internal const val NOTE_AUTHOR = "author_uid"
internal const val EDITED_BY = "edited_by"
internal const val EDITED_AT = "edited_at"
internal const val PREVIOUS_FIELDS = "previous_fields"

// the document field of a soft delete
internal const val DELETED = "deleted"

// how far back a listen starts before the newest document it holds
internal const val CURSOR_MARGIN_MS = 60_000L

// what a remote edit changes without it being a field the player edited
internal val NOT_PREVIOUS = setOf(UPDATED_AT, EDITED_BY, EDITED_AT, DELETED)

private const val PLACE_TABLE = "location"
private const val NPC_TABLE = "npc"
internal const val SESSION_TABLE = "session_note"
private const val QUEST_TABLE = "quest"
private const val SPECIES_TABLE = "species"
private const val PARTY_TABLE = "party_member"

internal val NOTES =
    SyncTable(
        "notes",
        NOTE_TABLE,
        refs = mapOf("session_note_id" to SESSION_TABLE),
        inSession = true,
        moments = setOf("created_at"),
    )

private val SPECIES = SyncTable("species", SPECIES_TABLE, localOnly = setOf("custom_type_id"))
private val PLACES = SyncTable("places", PLACE_TABLE, refs = mapOf("parent_id" to PLACE_TABLE))
private val NPCS =
    SyncTable(
        "npcs",
        NPC_TABLE,
        refs = mapOf("species_id" to SPECIES_TABLE),
        links = SyncLinks("placeKeys", "npc_location", "npc_id", "location_id", PLACE_TABLE),
    )
private val QUESTS =
    SyncTable("quests", QUEST_TABLE, refs = mapOf("given_by_npc_id" to NPC_TABLE, "location_id" to PLACE_TABLE))
private val SESSIONS =
    SyncTable("sessions", SESSION_TABLE, tracksEditor = false, moments = setOf("session_date", "ended_at"))

// shortcut: saved fights, tags and custom creature types stay local, add them with the room screens that show them
internal val SYNC_TABLES =
    listOf(
        // a custom creature type lives in a table of its own that does not travel yet
        SPECIES,
        PLACES,
        NPCS,
        QUESTS,
        // the fight a member fell in is not shared yet, the "я" mark belongs to each device's own player
        SyncTable(
            "party",
            PARTY_TABLE,
            localOnly = setOf("fell_combat_id", "is_player_character"),
            counters = setOf("hp_current"),
        ),
        SESSIONS,
        NOTES,
    )

private val MEMBER_REF = mapOf("party_member_id" to PARTY_TABLE)

/** the sheet and everything on the "я" tab, personal data that travels only between the devices of one account */
internal val SHEET_TABLES =
    listOf(
        SyncTable(
            "sheets",
            "character_sheet",
            refs = MEMBER_REF,
            tracksEditor = false,
            hardDelete = true,
            unique = "party_member_id",
        ),
        SyncTable("spells", "character_spell", refs = MEMBER_REF, tracksEditor = false, hardDelete = true),
        SyncTable("feats", "character_feat", refs = MEMBER_REF, tracksEditor = false, hardDelete = true),
        SyncTable("resources", "character_resource", refs = MEMBER_REF, tracksEditor = false, hardDelete = true),
        SyncTable(
            "items",
            "item",
            tracksEditor = false,
            hardDelete = true,
            kindRef = KindRef("owner_id", "owner_kind"),
        ),
    )

/** a campaign of this account outside rooms, all of it travels and the "я" mark too as it is the same player */
internal val OWN_TABLES =
    SYNC_TABLES.map { if (it.table == PARTY_TABLE) it.copy(localOnly = setOf("fell_combat_id")) else it } + SHEET_TABLES

/** what the engine watches for local edits, the synced tables and their link tables */
internal fun watched(tables: List<SyncTable>): Array<String> =
    (tables.map { it.table } + tables.mapNotNull { it.links?.table }).toTypedArray()

/** tables another engine fills that rows of [tables] point into, the hero card of the sheet in a room */
internal fun referenced(tables: List<SyncTable>): Array<String> {
    val kinds = if (tables.any { it.kindRef != null }) EntityKind.entries.mapNotNull(::mentionTable) else emptyList()
    return (tables.flatMap { it.refs.values } + kinds)
        .distinct()
        .filter { name -> tables.none { it.table == name } }
        .toTypedArray()
}

/** the table a mention of [kind] points into, null for a kind that does not travel */
internal fun mentionTable(kind: EntityKind): String? =
    when (kind) {
        EntityKind.PARTY -> PARTY_TABLE
        EntityKind.NPC -> NPC_TABLE
        EntityKind.QUEST -> QUEST_TABLE
        EntityKind.LOCATION -> PLACE_TABLE
        EntityKind.SPECIES -> SPECIES_TABLE
        EntityKind.ITEM -> null
    }

/** the document field of a column, `hp_current` becomes `hpCurrent` */
internal fun fieldOf(column: String): String {
    val parts = column.split('_')
    return parts.first() + parts.drop(1).joinToString("") { it.replaceFirstChar(Char::uppercaseChar) }
}
