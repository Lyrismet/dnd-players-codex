package com.lyrismet.incadent.feature.session.presentation.detail

import com.lyrismet.incadent.feature.campaign.domain.model.Campaign
import com.lyrismet.incadent.feature.campaign.domain.model.CampaignStatus
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.codex.domain.model.Location
import com.lyrismet.incadent.feature.codex.domain.model.PartyMember
import com.lyrismet.incadent.feature.codex.domain.model.PartyPresence
import com.lyrismet.incadent.feature.codex.presentation.summary.FakeLocationRepository
import com.lyrismet.incadent.feature.codex.presentation.summary.FakePartyRepository
import com.lyrismet.incadent.feature.combat.domain.model.CombatOutcome
import com.lyrismet.incadent.feature.combat.domain.model.CombatSide
import com.lyrismet.incadent.feature.combat.domain.preparation.FakeCombatRepository
import com.lyrismet.incadent.feature.combat.domain.results.member
import com.lyrismet.incadent.feature.combat.domain.results.strike
import com.lyrismet.incadent.feature.combat.presentation.summary.CombatPictureEvent
import com.lyrismet.incadent.feature.mention.domain.MentionEntity
import com.lyrismet.incadent.feature.mention.domain.token
import com.lyrismet.incadent.feature.session.domain.model.SessionEntry
import com.lyrismet.incadent.feature.session.presentation.text.SessionShareMode
import com.lyrismet.incadent.feature.session.presentation.text.SessionTextEvent
import com.lyrismet.incadent.feature.settings.presentation.NoCampaigns
import com.lyrismet.incadent.testing.awaitUntil
import com.lyrismet.incadent.testing.testOnOneThread
import com.lyrismet.incadent.testing.withAndroidLocals
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class OneCampaign(
    private val status: CampaignStatus,
) : CampaignRepository by NoCampaigns {
    override fun observeCurrent(): Flow<Campaign?> = flowOf(Campaign("c", "Морской дракон", status, 1, null, null))
}

// what the two pictures say and how their sheets open, send and close
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ru")
class SessionSharePresenterTest {
    private val cape = Location(5, "Мыс Кракена", "")
    private val mira =
        PartyMember(3, "Мира", "Колдунья", "", 7, "", true, PartyPresence.IN, null, null, "")
    private val combats = FakeCombatRepository()
    private val entries =
        FakeSessionEntryRepository(
            listOf(
                SessionEntry(1, NOTE_ID, evening, "Высадились, ${MentionEntity.LocationMention(5, cape.name).token()}"),
                SessionEntry(2, NOTE_ID, LocalDateTime(2026, 1, 2, 19, 0), "Утро"),
            ),
        )

    private suspend fun fight(): Long {
        val id = combats.create(NOTE_ID, evening)
        val hero = combats.addCombatant(id, member(0, "Мира", CombatSide.PARTY).copy(partyMemberId = mira.id))
        val rat = combats.addCombatant(id, member(0, "Крыса", CombatSide.ENEMY))
        combats.addEvent(id, strike(0, hero, rat, 12))
        combats.finish(id, CombatOutcome.VICTORY, evening)
        return id
    }

    private fun presenter(
        scope: CoroutineScope,
        status: CampaignStatus = CampaignStatus.LIVE,
    ) = sessionDetailPresenter(
        scope,
        entries,
        combats = combats,
        party = FakePartyRepository(mira),
        places = FakeLocationRepository(cape),
        campaigns = OneCampaign(status),
    ).withAndroidLocals()

    @Test
    fun `the session opens as text and turns into a picture`() =
        runTest {
            fight()
            presenter(backgroundScope).testOnOneThread {
                awaitUntil { it.feed.items.size > 3 && it.header.headerMentions.isNotEmpty() }
                    .eventSink(SessionDetailEvent.TextClicked)
                val asText = awaitUntil { it.textSheet != null }
                assertNull(asText.textSheet?.picture)
                asText.eventSink(SessionDetailEvent.Text(SessionTextEvent.ModeChanged(SessionShareMode.PICTURE)))

                val shown =
                    awaitUntil {
                        it.textSheet
                            ?.picture
                            ?.mentions
                            ?.isNotEmpty() == true
                    }
                val picture = assertNotNull(shown.textSheet?.picture)
                assertEquals("Буря", picture.title)
                assertTrue(picture.overline.endsWith("· Морской дракон"), picture.overline)
                assertEquals("1–2 января 2026 · 2 дня · 2 заметки", picture.dates)
                assertEquals(listOf("Мыс Кракена"), picture.mentions.map { it.label })
                assertEquals(listOf("Крыса"), picture.fights.map { it.title })

                shown.eventSink(SessionDetailEvent.Text(SessionTextEvent.SendClicked))
                val sending = awaitUntil { it.textSheet?.sendingPicture == true }
                assertNull(sending.textSheet?.shareNow)
                sending.eventSink(SessionDetailEvent.Text(SessionTextEvent.Shared))
                awaitUntil { it.textSheet?.sendingPicture == false }
                    .eventSink(SessionDetailEvent.Text(SessionTextEvent.Dismissed))
                awaitUntil { it.textSheet == null }
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `a fight goes out as a picture with its place and classes`() =
        runTest {
            val id = fight()
            presenter(backgroundScope).testOnOneThread {
                awaitUntil { it.feed.items.size > 3 && !it.isLoading }
                    .eventSink(SessionDetailEvent.CombatShareClicked(id))

                val shown =
                    awaitUntil {
                        it.combatPicture
                            ?.picture
                            ?.place
                            ?.startsWith("Морской") == true
                    }
                val picture = assertNotNull(shown.combatPicture).picture
                assertTrue(picture.place.endsWith("· 1 января 2026"), picture.place)
                assertEquals(listOf("Колдунья 7 ур.", ""), picture.table.rows.map { it.subtitle })

                shown.eventSink(SessionDetailEvent.CombatPicture(CombatPictureEvent.SendClicked))
                awaitUntil { it.combatPicture?.sending == true }
                    .eventSink(SessionDetailEvent.CombatPicture(CombatPictureEvent.Shared))
                val sent = awaitUntil { it.combatPicture?.sending == false }
                sent.eventSink(SessionDetailEvent.CombatPicture(CombatPictureEvent.Dismissed))
                awaitUntil { it.combatPicture == null }
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `an archived campaign shares a fight but does not delete it`() =
        runTest {
            val id = fight()
            presenter(backgroundScope, CampaignStatus.ARCHIVED).testOnOneThread {
                val ready = awaitUntil { it.readOnly && it.feed.items.size > 3 }
                ready.eventSink(SessionDetailEvent.CombatDeleteClicked(id))
                ready.eventSink(SessionDetailEvent.CombatShareClicked(id))
                assertFalse(awaitUntil { it.combatPicture != null }.combatDeleteVisible)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
