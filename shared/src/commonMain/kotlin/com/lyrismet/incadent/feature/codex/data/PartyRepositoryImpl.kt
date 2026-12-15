package com.lyrismet.incadent.feature.codex.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.lyrismet.incadent.core.campaign.CurrentCampaign
import com.lyrismet.incadent.core.campaign.observe
import com.lyrismet.incadent.core.coroutines.DatabaseDispatcher
import com.lyrismet.incadent.core.identity.orNewOriginId
import com.lyrismet.incadent.db.AppDatabase
import com.lyrismet.incadent.domain.model.Photo
import com.lyrismet.incadent.feature.codex.domain.grouping.decodeClasses
import com.lyrismet.incadent.feature.codex.domain.grouping.decodeVulnerabilities
import com.lyrismet.incadent.feature.codex.domain.grouping.encodeClasses
import com.lyrismet.incadent.feature.codex.domain.grouping.encodeVulnerabilities
import com.lyrismet.incadent.feature.codex.domain.grouping.with
import com.lyrismet.incadent.feature.codex.domain.grouping.withClassSummary
import com.lyrismet.incadent.feature.codex.domain.model.DamageState
import com.lyrismet.incadent.feature.codex.domain.model.DamageType
import com.lyrismet.incadent.feature.codex.domain.model.PartyMember
import com.lyrismet.incadent.feature.codex.domain.model.PartyPresence
import com.lyrismet.incadent.feature.codex.domain.repository.CharacterPlayers
import com.lyrismet.incadent.feature.codex.domain.repository.PartyRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class PartyRepositoryImpl(
    private val database: AppDatabase,
    private val current: CurrentCampaign,
    private val players: CharacterPlayers,
) : PartyRepository {
    private val queries = database.partyMemberQueries

    override fun observeAll(): Flow<List<PartyMember>> =
        current.observe { campaignId ->
            combine(
                queries.selectAll(campaignId, ::toDomain).asFlow().mapToList(DatabaseDispatcher),
                players.observePlayers(),
            ) { members, players ->
                members.map { member ->
                    val player = players[member.originId] ?: return@map member
                    member.copy(
                        hiddenPlayer = player.name.takeIf { player.hidden },
                        // the room knows whose hero it is, the record keeps the name its own device gave
                        playerName = member.playerName.ifBlank { player.name },
                    )
                }
            }
        }

    override suspend fun getById(id: Long): PartyMember? =
        withContext(DatabaseDispatcher) {
            queries.selectById(id, ::toDomainFull).executeAsOneOrNull()
        }

    override suspend fun setFallen(
        id: Long,
        fallen: Boolean,
        combatId: Long?,
    ) {
        withContext(DatabaseDispatcher) { queries.setFallen(fallen, combatId.takeIf { fallen }, id) }
    }

    override suspend fun setVulnerabilities(
        id: Long,
        vulnerabilities: Map<DamageType, DamageState>,
    ) {
        withContext(DatabaseDispatcher) { queries.setVulnerabilities(vulnerabilities.encodeVulnerabilities(), id) }
    }

    override suspend fun setVulnerability(
        id: Long,
        type: DamageType,
        state: DamageState?,
    ) {
        withContext(DatabaseDispatcher) {
            database.transaction {
                val stored = queries.selectById(id, ::toDomainFull).executeAsOneOrNull() ?: return@transaction
                queries.setVulnerabilities(stored.vulnerabilities.with(type, state).encodeVulnerabilities(), id)
            }
        }
    }

    override suspend fun setHpMaxApprox(
        id: Long,
        approx: Boolean,
    ) {
        withContext(DatabaseDispatcher) { queries.setHpMaxApprox(approx, id) }
    }

    override suspend fun setCharacterExtras(
        id: Long,
        hpBonusPerLevel: Int,
        lastLevelGain: Int?,
    ) {
        withContext(DatabaseDispatcher) {
            queries.setCharacterExtras(hpBonusPerLevel.toLong(), lastLevelGain?.toLong(), id)
        }
    }

    override suspend fun saveLevelUp(
        player: PartyMember,
        followers: List<PartyMember>,
    ) {
        withContext(DatabaseDispatcher) {
            database.transaction {
                upsertRow(player)
                writeExtras(player)
                followers.forEach { upsertRow(it) }
            }
        }
    }

    override suspend fun restore(members: List<PartyMember>) {
        withContext(DatabaseDispatcher) {
            database.transaction {
                members.forEach {
                    upsertRow(it)
                    writeExtras(it)
                    queries.setHpMaxApprox(it.hpMaxApprox, it.id)
                }
            }
        }
    }

    private fun writeExtras(member: PartyMember) =
        queries.setCharacterExtras(
            member.hpBonusPerLevel.toLong(),
            member.lastLevelGain?.toLong(),
            member.id,
        )

    // the "вы" flag is unique per campaign - saving a player character clears it from everyone else
    override suspend fun upsert(entity: PartyMember): Long =
        withContext(DatabaseDispatcher) { database.transactionWithResult { upsertRow(entity) } }

    private fun upsertRow(member: PartyMember): Long {
        val entity = member.withClassSummary()
        val stored =
            if (entity.id == 0L) null else queries.selectById(entity.id, ::toDomainFull).executeAsOneOrNull()
        val id =
            if (stored != null) {
                queries.update(
                    name = entity.name,
                    character_class = entity.characterClass,
                    subclass = entity.subclass,
                    race = entity.race,
                    level = entity.level?.toLong(),
                    player_name = entity.playerName,
                    is_player_character = entity.isPlayerCharacter,
                    presence = entity.presence,
                    hp_max = entity.hpMax?.toLong(),
                    hp_current = entity.hpCurrent?.toLong(),
                    description = entity.description,
                    classes = entity.classes.encodeClasses(),
                    id = entity.id,
                )
                queries.setHpMaxApprox(hpMaxApproxAfter(stored, entity), entity.id)
                mirrorToCombat(queries, entity.id)
                writePhotoIfChanged(
                    entity.portrait,
                    stored.portrait,
                ) { full, thumb, source -> queries.setPortrait(full, thumb, source, entity.id) }
                entity.id
            } else {
                insert(entity)
            }
        if (entity.isPlayerCharacter) queries.clearOtherPlayerCharacters(id, current.requireId())
        return id
    }

    // a record of a known id that is gone comes back under that id, so the "@" tokens in notes find it again
    private fun insert(member: PartyMember): Long {
        if (member.id != 0L) {
            queries.insertWithId(
                id = member.id,
                name = member.name,
                character_class = member.characterClass,
                subclass = member.subclass,
                race = member.race,
                level = member.level?.toLong(),
                player_name = member.playerName,
                is_player_character = member.isPlayerCharacter,
                presence = member.presence,
                hp_max = member.hpMax?.toLong(),
                hp_current = member.hpCurrent?.toLong(),
                description = member.description,
                fallen = member.fallen,
                fell_combat_id = member.fellCombatId,
                portrait = member.portrait?.full,
                portrait_thumb = member.portrait?.thumb,
                campaign_id = current.requireId(),
                origin_id = member.originId.orNewOriginId(),
                vulnerabilities = member.vulnerabilities.encodeVulnerabilities(),
                photo_source = member.portrait?.source,
                classes = member.classes.encodeClasses(),
            )
            return member.id
        }
        queries.insert(
            name = member.name,
            character_class = member.characterClass,
            subclass = member.subclass,
            race = member.race,
            level = member.level?.toLong(),
            player_name = member.playerName,
            is_player_character = member.isPlayerCharacter,
            presence = member.presence,
            hp_max = member.hpMax?.toLong(),
            hp_current = member.hpCurrent?.toLong(),
            description = member.description,
            portrait = member.portrait?.full,
            portrait_thumb = member.portrait?.thumb,
            campaign_id = current.requireId(),
            origin_id = member.originId.orNewOriginId(),
            vulnerabilities = member.vulnerabilities.encodeVulnerabilities(),
            photo_source = member.portrait?.source,
            classes = member.classes.encodeClasses(),
        )
        return queries.lastInsertRowId().executeAsOne()
    }

    override suspend fun delete(id: Long) {
        withContext(DatabaseDispatcher) {
            queries.softDelete(id)
        }
    }

    // one param per party_member column - dictated by SQLDelight's generated query mapper shape, not real complexity
    @Suppress("LongParameterList")
    private fun toDomain(
        id: Long,
        name: String,
        characterClass: String,
        subclass: String,
        race: String,
        level: Long?,
        playerName: String,
        isPlayerCharacter: Boolean,
        presence: PartyPresence,
        hpMax: Long?,
        hpCurrent: Long?,
        description: String,
        fallen: Boolean,
        fellCombatId: Long?,
        portraitThumb: ByteArray?,
        originId: String,
        vulnerabilities: String,
        hpMaxApprox: Boolean,
        hpBonusPerLevel: Long,
        lastLevelGain: Long?,
        classes: String,
    ) = PartyMember(
        id = id,
        name = name,
        characterClass = characterClass,
        subclass = subclass,
        race = race,
        level = level?.toInt(),
        playerName = playerName,
        isPlayerCharacter = isPlayerCharacter,
        presence = presence,
        hpMax = hpMax?.toInt(),
        hpCurrent = hpCurrent?.toInt(),
        description = description,
        portrait = portraitThumb?.let { Photo(it) },
        fallen = fallen,
        fellCombatId = fellCombatId,
        originId = originId,
        vulnerabilities = decodeVulnerabilities(vulnerabilities),
        hpMaxApprox = hpMaxApprox,
        hpBonusPerLevel = hpBonusPerLevel.toInt(),
        lastLevelGain = lastLevelGain?.toInt(),
        classes = decodeClasses(classes),
    )

    // the by-id row also carries the full jpeg
    @Suppress("LongParameterList")
    private fun toDomainFull(
        id: Long,
        name: String,
        characterClass: String,
        subclass: String,
        race: String,
        level: Long?,
        playerName: String,
        isPlayerCharacter: Boolean,
        presence: PartyPresence,
        hpMax: Long?,
        hpCurrent: Long?,
        description: String,
        fallen: Boolean,
        fellCombatId: Long?,
        portraitThumb: ByteArray?,
        portrait: ByteArray?,
        originId: String,
        vulnerabilities: String,
        photoSource: ByteArray?,
        hpMaxApprox: Boolean,
        hpBonusPerLevel: Long,
        lastLevelGain: Long?,
        classes: String,
    ) = toDomain(
        id,
        name,
        characterClass,
        subclass,
        race,
        level,
        playerName,
        isPlayerCharacter,
        presence,
        hpMax,
        hpCurrent,
        description,
        fallen,
        fellCombatId,
        portraitThumb,
        originId,
        vulnerabilities,
        hpMaxApprox,
        hpBonusPerLevel,
        lastLevelGain,
        classes,
    ).copy(portrait = portraitThumb?.let { Photo(it, portrait, photoSource) })
}

/** a maximum typed anew is exact, a level that rose over an unchanged maximum makes it a guess */
private fun hpMaxApproxAfter(
    stored: PartyMember,
    entity: PartyMember,
): Boolean =
    when {
        entity.hpMax == null || entity.hpMax != stored.hpMax -> false
        stored.level != null && entity.level != null && entity.level > stored.level -> true
        else -> stored.hpMaxApprox
    }
