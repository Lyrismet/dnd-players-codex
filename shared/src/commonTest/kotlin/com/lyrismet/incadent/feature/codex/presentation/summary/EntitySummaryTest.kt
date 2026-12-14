package com.lyrismet.incadent.feature.codex.presentation.summary

import com.lyrismet.incadent.core.designsystem.component.PortraitMark
import com.lyrismet.incadent.core.preferences.SessionNumbering
import com.lyrismet.incadent.feature.codex.domain.model.Location
import com.lyrismet.incadent.feature.codex.domain.model.Npc
import com.lyrismet.incadent.feature.codex.domain.model.NpcLifeState
import com.lyrismet.incadent.feature.codex.domain.model.NpcStatus
import com.lyrismet.incadent.feature.codex.domain.model.PartyMember
import com.lyrismet.incadent.feature.codex.domain.model.PartyPresence
import com.lyrismet.incadent.feature.codex.domain.model.Quest
import com.lyrismet.incadent.feature.codex.domain.model.QuestStatus
import com.lyrismet.incadent.feature.codex.presentation.quickedit.QuickEditField
import com.lyrismet.incadent.feature.combat.domain.grouping.EnemyChip
import com.lyrismet.incadent.feature.combat.domain.results.CombatFacts
import com.lyrismet.incadent.feature.combat.domain.results.Fall
import com.lyrismet.incadent.feature.combat.domain.results.PartyCombatFacts
import com.lyrismet.incadent.feature.mention.domain.MentionEntity
import com.lyrismet.incadent.feature.mention.domain.MentionIndex
import com.lyrismet.incadent.feature.mention.domain.mentionEntitiesFrom
import com.lyrismet.incadent.feature.mention.domain.token
import com.lyrismet.incadent.feature.session.domain.model.SessionEntry
import com.lyrismet.incadent.feature.session.domain.model.SessionNote
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val npcStatusLabels =
    mapOf(
        NpcStatus.FRIEND to "Друг",
        NpcStatus.ENEMY to "Враг",
        NpcStatus.NEUTRAL to "Нейтрал",
    )

private val npcLifeLabels =
    mapOf(
        NpcLifeState.ALIVE to "Жив",
        NpcLifeState.DEAD to "Мёртв",
    )

private val partyPresenceLabels =
    mapOf(
        PartyPresence.IN to "В составе",
        PartyPresence.AWAY to "Отсутствует",
    )

private val questStatusLabels =
    mapOf(
        QuestStatus.ACTIVE to "Активен",
        QuestStatus.COMPLETED to "Выполнен",
        QuestStatus.FAILED to "Провален",
    )

private val ragnar =
    Npc(
        id = 1,
        name = "Рагнар",
        status = NpcStatus.FRIEND,
        lifeState = NpcLifeState.ALIVE,
        description = "Кузнец",
        locationIds = listOf(2),
        race = "Дварф",
    )
private val lira =
    PartyMember(
        id = 7,
        name = "Лира",
        characterClass = "Волшебница",
        race = "Эльфийка",
        level = 5,
        playerName = "",
        isPlayerCharacter = true,
        presence = PartyPresence.IN,
        hpMax = 28,
        hpCurrent = 22,
        description = "Школа Воплощения",
        portrait = null,
    )
private val forge = Location(id = 2, name = "Кузница", description = "")
private val swordQuest =
    Quest(id = 3, title = "Меч", status = QuestStatus.ACTIVE, reward = "50 золота", givenByNpcId = 1, locationId = null)

private val mentioningNote =
    SessionNote(id = 100, title = "Встреча", sessionDate = LocalDateTime(2026, 9, 1, 10, 0), endedAt = null)
private val mentioningEntry =
    SessionEntry(
        id = 1000,
        sessionNoteId = 100,
        createdAt = LocalDateTime(2026, 9, 1, 10, 5),
        body = "Поговорили с ${MentionEntity.NpcMention(
            1,
            "Рагнар",
            NpcStatus.FRIEND,
            NpcLifeState.ALIVE,
        ).token()} про меч",
    )
private val unrelatedNote =
    SessionNote(id = 200, title = "Другая", sessionDate = LocalDateTime(2026, 9, 2, 10, 0), endedAt = null)
private val unrelatedEntry =
    SessionEntry(
        id = 2000,
        sessionNoteId = 200,
        createdAt = LocalDateTime(2026, 9, 2, 10, 5),
        body = "Ничего интересного",
    )

private fun lookup(
    npcs: List<Npc> = listOf(ragnar),
    locations: List<Location> = listOf(forge),
    quests: List<Quest> = listOf(swordQuest),
    numbering: SessionNumbering = SessionNumbering.ROMAN,
    parties: List<PartyMember> = listOf(lira),
): EntityLookup {
    val candidates = MentionIndex(mentionEntitiesFrom(npcs, locations, quests))
    return EntityLookup(
        npcs = npcs,
        locations = locations,
        quests = quests,
        npcStatusLabels = npcStatusLabels,
        npcLifeLabels = npcLifeLabels,
        questStatusLabels = questStatusLabels,
        parties = parties,
        partyPresenceLabels = partyPresenceLabels,
        partyYouLabel = "Вы",
        partyHiddenLabel = "",
        sessionNotes = listOf(mentioningNote, unrelatedNote),
        sessionEntries = listOf(mentioningEntry, unrelatedEntry),
        mentionIndex = candidates,
        sessionNumbering = numbering,
    )
}

class EntitySummaryTest {
    @Test
    fun `buildEntitySummary returns null when the ref cannot be resolved`() {
        assertNull(buildEntitySummary(EntityRef.Npc(999), lookup()))
    }

    @Test
    fun `buildEntitySummary for an npc includes its location and given quests`() {
        val summary = buildEntitySummary(EntityRef.Npc(1), lookup()) as EntitySummaryItem.NpcSummary

        assertEquals("Рагнар", summary.name)
        assertEquals("Дварф", summary.subtitle)
        assertEquals(4, summary.facts.size)
        val shown = summary.groups.filter { it.items.isNotEmpty() }
        assertEquals(1, shown.size)
        assertEquals(1, shown.single().items.size)
    }

    @Test
    fun `buildEntitySummary for an npc without a location keeps the location row as a dash and omits the groups`() {
        val loner = ragnar.copy(id = 5, locationIds = emptyList())
        val summary = buildEntitySummary(EntityRef.Npc(5), lookup(npcs = listOf(loner))) as EntitySummaryItem.NpcSummary

        assertEquals(4, summary.facts.size)
        assertEquals(FactValue.Links(emptyList()), summary.facts.last().value)
        // the quests group stays so it can be filled by holding it, but it lists nothing
        assertTrue(summary.groups.none { it.items.isNotEmpty() })
        assertEquals(QuickEditField.GIVEN_QUESTS, summary.groups.single().edit)
    }

    @Test
    fun `buildEntitySummary for a quest includes the giver and location when present`() {
        val summary = buildEntitySummary(EntityRef.Quest(3), lookup()) as EntitySummaryItem.QuestSummary

        assertEquals("Меч", summary.title)
        // giver, reward and location - swordQuest has no location, so that row is a dash
        assertEquals(3, summary.facts.size)
        assertEquals(QuickEditField.PLACE, summary.facts[2].edit)
        assertEquals(FactValue.Text(""), summary.facts[2].value)
    }

    @Test
    fun `buildEntitySummary for a quest carries its description`() {
        val described = swordQuest.copy(id = 7, description = "Найти три фрагмента")
        val summary =
            buildEntitySummary(EntityRef.Quest(7), lookup(quests = listOf(described))) as EntitySummaryItem.QuestSummary

        assertEquals("Найти три фрагмента", summary.description)
    }

    @Test
    fun `buildEntitySummary for a quest without a giver keeps the giver row as a dash`() {
        val orphanQuest = swordQuest.copy(id = 6, givenByNpcId = null)
        val summary =
            buildEntitySummary(
                EntityRef.Quest(6),
                lookup(quests = listOf(orphanQuest)),
            ) as EntitySummaryItem.QuestSummary

        assertEquals(FactValue.Text(""), summary.facts.first().value)
    }

    @Test
    fun `buildEntitySummary for a location groups the npcs and quests found there`() {
        val questAtForge = swordQuest.copy(locationId = 2)
        val summary =
            buildEntitySummary(
                EntityRef.Location(2),
                lookup(quests = listOf(questAtForge)),
            ) as EntitySummaryItem.LocationSummary

        assertEquals(2, summary.groups.count { it.items.isNotEmpty() })
    }

    @Test
    fun `an npc quests group offers every quest and ticks the ones it gave`() {
        val other = swordQuest.copy(id = 8, title = "Чужой", givenByNpcId = null)
        val summary =
            buildEntitySummary(
                EntityRef.Npc(1),
                lookup(quests = listOf(swordQuest, other)),
            ) as EntitySummaryItem.NpcSummary

        val options = summary.groups.single().options
        assertEquals(listOf(true, false), options.map { it.isSelected })
    }

    @Test
    fun `a location only ticks the npcs met right there not the ones of a place inside`() {
        val inner = Location(id = 10, name = "Подвал", description = "", parentId = 2)
        val dweller = ragnar.copy(id = 11, name = "Жилец", locationIds = listOf(10))
        val summary =
            buildEntitySummary(
                EntityRef.Location(2),
                lookup(npcs = listOf(ragnar, dweller), locations = listOf(forge, inner)),
            ) as EntitySummaryItem.LocationSummary

        val residents = summary.groups.single { it.edit == QuickEditField.RESIDENTS }
        // both are listed, only the one that names this place is ticked
        assertEquals(2, residents.items.size)
        assertEquals(listOf(true, false), residents.options.map { it.isSelected })
    }

    @Test
    fun `buildEntitySummary for a location with nothing there has no groups`() {
        val emptyLocation = Location(id = 9, name = "Пустошь", description = "")
        val summary =
            buildEntitySummary(
                EntityRef.Location(9),
                lookup(locations = listOf(emptyLocation)),
            ) as EntitySummaryItem.LocationSummary

        assertTrue(summary.groups.none { it.items.isNotEmpty() })
    }

    @Test
    fun `buildEntitySummary finds only the session note that actually mentions the entity`() {
        val summary = buildEntitySummary(EntityRef.Npc(1), lookup()) as EntitySummaryItem.NpcSummary

        assertEquals(1, summary.relatedNotes.size)
        val related = summary.relatedNotes.single()
        assertEquals(100L, related.sessionNoteId)
        assertEquals(1000L, related.entryId)
        assertEquals(1, related.matchCount)
    }

    @Test
    fun `buildEntitySummary labels related notes with the chosen session numbering`() {
        val roman = buildEntitySummary(EntityRef.Npc(1), lookup()) as EntitySummaryItem.NpcSummary
        val arabic =
            buildEntitySummary(
                EntityRef.Npc(1),
                lookup(numbering = SessionNumbering.ARABIC),
            ) as EntitySummaryItem.NpcSummary

        assertEquals("I", roman.relatedNotes.single().numberLabel)
        assertEquals("1", arabic.relatedNotes.single().numberLabel)
    }

    @Test
    fun `buildEntitySummary for a dead npc keeps the relation and marks the condition`() {
        val dead = ragnar.copy(lifeState = NpcLifeState.DEAD)
        val summary = buildEntitySummary(EntityRef.Npc(1), lookup(npcs = listOf(dead))) as EntitySummaryItem.NpcSummary

        assertTrue(summary.isDead)
        assertEquals("Друг · Мёртв", summary.statusLabel)
    }

    @Test
    fun `buildEntitySummary for a party member shows its class and the you flag`() {
        val summary = buildEntitySummary(EntityRef.Party(7), lookup()) as EntitySummaryItem.PartySummary

        assertEquals("Волшебница · Вы", summary.overlineValue)
        assertEquals(PortraitMark.Letter("Л"), summary.emblem.mark)
        assertEquals("Вы", (summary.facts.first().value as FactValue.Text).text)
    }

    @Test
    fun `buildEntitySummary returns null for an unknown party member`() {
        assertNull(buildEntitySummary(EntityRef.Party(99), lookup()))
    }

    @Test
    fun `buildEntitySummary for a fallen party member carries the fall and the chronicle`() {
        val fallen = lira.copy(fallen = true, fellCombatId = 9)
        val facts =
            CombatFacts(
                species = emptyMap(),
                party = mapOf(7L to PartyCombatFacts(sessions = 2, fights = 3, damage = 41)),
                falls = mapOf(9L to Fall(100, listOf(EnemyChip("Гоблин", 3, several = true)))),
            )
        val summary =
            buildEntitySummary(EntityRef.Party(7), lookup(parties = listOf(fallen)).copy(facts = facts))
                as EntitySummaryItem.PartySummary

        val fall = assertNotNull(summary.fall)
        assertEquals(100L, fall.sessionNoteId)
        assertEquals("I", fall.sessionLabel)
        assertEquals("Гоблин ×3", fall.foes)
        assertEquals(Triple(2, 3, 41), Triple(fall.sessions, fall.fights, fall.damage))
    }

    @Test
    fun `buildEntitySummary for a living party member has no fall`() {
        val summary = buildEntitySummary(EntityRef.Party(7), lookup()) as EntitySummaryItem.PartySummary
        assertNull(summary.fall)
    }

    @Test
    fun `a hidden character shows the player and nothing of the record`() {
        val summary = buildEntitySummary(EntityRef.Party(7), lookup(parties = listOf(lira.copy(hiddenPlayer = "Лена"))))
        val card = assertNotNull(summary as? EntitySummaryItem.PartySummary)
        assertTrue(card.hidden)
        assertEquals("Лена", card.name)
        assertTrue(card.facts.isEmpty() && card.description.isEmpty() && card.overlineValue.isEmpty())
    }
}
