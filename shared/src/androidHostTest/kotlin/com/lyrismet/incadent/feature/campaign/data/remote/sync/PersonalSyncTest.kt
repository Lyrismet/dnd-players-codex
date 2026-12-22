package com.lyrismet.incadent.feature.campaign.data.remote.sync

import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

// two phones of one account, the own campaign and the sheet of a room under users/{uid}
class PersonalSyncTest {
    private val server = FakeServer()
    private val a = SyncPeer(server, OWN, UID)
    private val b = SyncPeer(server, OWN, UID)

    private fun TestScope.own(peer: SyncPeer): Job =
        backgroundScope.launch {
            peer.engine("$CAMPAIGNS/$OWN", OWN_TABLES).run()
        }

    private fun TestScope.list(peer: SyncPeer): Job =
        backgroundScope.launch {
            val library = peer.library(CAMPAIGNS)
            library.start()
            library.run()
        }

    @Test
    fun `an own campaign made on one phone arrives whole on the other`() =
        runTest {
            val fresh = SyncPeer(server, OWN, UID)
            fresh.exec("DELETE FROM campaign WHERE id = ?", OWN)
            a.exec("UPDATE campaign SET name = 'Sea' WHERE id = ?", OWN)
            a.addSession("Day 1")
            a.addNote("Day 1", "the storm")
            a.addNpc("Bob")
            a.addMember("Lira", hp = 20)
            a.exec("UPDATE party_member SET is_player_character = 1 WHERE name = 'Lira'")
            a.addSheet("Lira", gold = 12)
            a.exec(
                "INSERT INTO character_spell(party_member_id, name, campaign_id) VALUES (${a.memberId(
                    "Lira",
                )}, 'Light', ?)",
                OWN,
            )
            a.exec(
                "INSERT INTO item(name, owner_kind, owner_id, campaign_id) VALUES ('Rope', 'PARTY', ${a.memberId(
                    "Lira",
                )}, ?)",
                OWN,
            )
            list(a)
            own(a)
            list(fresh)
            settle()
            assertEquals("Sea", fresh.text("SELECT name FROM campaign WHERE id = ?", OWN))

            backgroundScope.launch { fresh.ownEngine().run() }
            settle()

            assertEquals("the storm", fresh.text("SELECT body FROM session_entry"))
            assertEquals("Bob", fresh.text("SELECT name FROM npc WHERE campaign_id = ?", OWN))
            assertEquals("1", fresh.text("SELECT is_player_character FROM party_member WHERE name = 'Lira'"))
            assertEquals("12", fresh.text("SELECT coin_gold FROM character_sheet"))
            assertEquals("Light", fresh.text("SELECT name FROM character_spell"))
            assertEquals(fresh.memberId("Lira"), fresh.text("SELECT owner_id FROM item WHERE name = 'Rope'"))
        }

    @Test
    fun `a note written on the second phone shows on the first`() =
        runTest {
            a.addSession("Day 1")
            own(a)
            own(b)
            settle()
            b.addNote("Day 1", "written at home")
            settle()

            assertEquals("written at home", a.text("SELECT body FROM session_entry"))
        }

    @Test
    fun `hit points changed on two phones add up`() =
        runTest {
            a.addMember("Lira", hp = 20)
            own(a)
            own(b)
            settle()
            a.exec("UPDATE party_member SET hp_current = hp_current - 3 WHERE name = 'Lira'")
            b.exec("UPDATE party_member SET hp_current = hp_current - 4 WHERE name = 'Lira'")
            settle()

            assertEquals("13", a.text("SELECT hp_current FROM party_member WHERE name = 'Lira'"))
            assertEquals("13", b.text("SELECT hp_current FROM party_member WHERE name = 'Lira'"))
        }

    @Test
    fun `the sheet in a room reaches the other phone and never the room`() =
        runTest {
            val first = SyncPeer(server, "room-a", UID)
            val second = SyncPeer(server, "room-b", UID)
            first.addMember("Lira", hp = 20)
            first.addSheet("Lira", gold = 5)
            first.exec(
                "INSERT INTO character_resource(party_member_id, name, max_value, current_value, campaign_id) " +
                    "VALUES (${first.memberId("Lira")}, 'Ki', 3, 3, ?)",
                "room-a",
            )
            listOf(first, second).forEach { peer ->
                backgroundScope.launch { peer.engine().run() }
                backgroundScope.launch { peer.engine(SHEETS, SHEET_TABLES).run() }
            }
            settle()
            second.exec("UPDATE character_resource SET current_value = 1")
            second.exec("UPDATE character_sheet SET coin_gold = 9")
            settle()

            assertEquals("1", first.text("SELECT current_value FROM character_resource"))
            assertEquals("9", first.text("SELECT coin_gold FROM character_sheet"))
            val sheetCollections = SHEET_TABLES.map { it.collection }
            assertTrue(
                server.paths().none { path ->
                    path.startsWith(SyncPeer.ROOM) &&
                        sheetCollections.any(path::endsWith)
                },
            )
            // another player of the room syncs the room only and gets no sheet
            val other = SyncPeer(server, "room-c", "uid-other")
            backgroundScope.launch { other.engine().run() }
            settle()
            assertEquals("Lira", other.text("SELECT name FROM party_member"))
            assertNull(other.text("SELECT coin_gold FROM character_sheet"))
        }

    @Test
    fun `a sheet that came before its hero card lands once the room brings the card`() =
        runTest {
            val first = SyncPeer(server, "room-a", UID)
            val second = SyncPeer(server, "room-b", UID)
            first.addMember("Lira", hp = 20)
            first.addSheet("Lira", gold = 5)
            backgroundScope.launch { first.engine().run() }
            backgroundScope.launch { first.engine(SHEETS, SHEET_TABLES).run() }
            settle()

            backgroundScope.launch { second.engine(SHEETS, SHEET_TABLES).run() }
            settle()
            assertNull(second.text("SELECT coin_gold FROM character_sheet"))
            backgroundScope.launch { second.engine().run() }
            settle()

            assertEquals("5", second.text("SELECT coin_gold FROM character_sheet"))
        }

    @Test
    fun `a spell deleted on one phone goes on the other and an undo brings it back`() =
        runTest {
            a.addMember("Lira", hp = 20)
            a.exec(
                "INSERT INTO character_spell(party_member_id, name, campaign_id) VALUES (${a.memberId(
                    "Lira",
                )}, 'Light', ?)",
                OWN,
            )
            own(a)
            own(b)
            settle()
            assertEquals("Light", b.text("SELECT name FROM character_spell"))
            val key = a.text("SELECT origin_id FROM character_spell")

            a.exec("DELETE FROM character_spell")
            settle()
            assertNull(b.text("SELECT name FROM character_spell"))

            a.exec(
                "INSERT INTO character_spell(party_member_id, name, campaign_id, origin_id) VALUES (${a.memberId(
                    "Lira",
                )}, 'Light', ?, ?)",
                OWN,
                key,
            )
            settle()
            assertEquals("Light", b.text("SELECT name FROM character_spell"))
        }

    @Test
    fun `a deleted campaign does not send its rows as deleted`() =
        runTest {
            a.addMember("Lira", hp = 20)
            a.exec(
                "INSERT INTO character_spell(party_member_id, name, campaign_id) VALUES (${a.memberId(
                    "Lira",
                )}, 'Light', ?)",
                OWN,
            )
            own(a)
            own(b)
            settle()
            a.exec("DELETE FROM campaign WHERE id = ?", OWN)
            settle()

            assertEquals("Light", b.text("SELECT name FROM character_spell"))
        }

    @Test
    fun `two sheets made apart settle on one`() =
        runTest {
            a.addMember("Lira", hp = 20)
            own(a)
            own(b)
            settle()
            a.addSheet("Lira", gold = 1)
            b.addSheet("Lira", gold = 2)
            settle()
            settle()

            assertEquals(
                a.text("SELECT origin_id FROM character_sheet"),
                b.text("SELECT origin_id FROM character_sheet"),
            )
            assertEquals(
                a.text("SELECT coin_gold FROM character_sheet"),
                b.text("SELECT coin_gold FROM character_sheet"),
            )
        }

    @Test
    fun `a campaign deleted on one phone goes on the other`() =
        runTest {
            a.addCampaign("second")
            list(a)
            list(b)
            settle()
            assertEquals("Campaign second", b.text("SELECT name FROM campaign WHERE id = 'second'"))

            a.exec("DELETE FROM campaign WHERE id = 'second'")
            settle()

            assertNull(b.text("SELECT name FROM campaign WHERE id = 'second'"))
        }

    @Test
    fun `a room sent before it got its room leaves the other phone`() =
        runTest {
            list(a)
            list(b)
            // creating a room writes the campaign first and its room after the server answers
            a.addCampaign("room")
            settle()
            assertEquals("Campaign room", b.text("SELECT name FROM campaign WHERE id = 'room'"))

            a.exec("UPDATE campaign SET room_id = 'r1' WHERE id = 'room'")
            settle()
            a.exec("DELETE FROM campaign WHERE id = 'room'")
            settle()

            assertNull(b.text("SELECT name FROM campaign WHERE id = 'room'"))
            assertEquals("Campaign $OWN", b.text("SELECT name FROM campaign WHERE id = ?", OWN))
        }

    @Test
    fun `a room joined on one phone comes to the other once`() =
        runTest {
            a.addCampaign("joined")
            a.exec("UPDATE campaign SET room_id = 'r1', room_owner = 1 WHERE id = 'joined'")
            b.addCampaign("mine")
            list(a)
            list(b)
            settle()
            b.exec("UPDATE campaign SET name = 'Renamed' WHERE id = ?", OWN)
            settle()

            assertEquals("1", b.text("SELECT count(*) FROM campaign WHERE room_id = 'r1'"))
            assertEquals("1", b.text("SELECT room_owner FROM campaign WHERE room_id = 'r1'"))
            assertEquals("Campaign joined", b.text("SELECT name FROM campaign WHERE room_id = 'r1'"))
            assertNull(b.text("SELECT name FROM campaign WHERE id = 'joined'"))
            assertEquals("1", a.text("SELECT count(*) FROM campaign WHERE room_id = 'r1'"))
        }

    @Test
    fun `a room the account is no longer in stays away`() =
        runTest {
            a.addCampaign("left")
            a.exec("UPDATE campaign SET room_id = 'r1' WHERE id = 'left'")
            list(a)
            backgroundScope.launch {
                val library = b.library(CAMPAIGNS) { false }
                library.start()
                library.run()
            }
            settle()

            assertEquals("0", b.text("SELECT count(*) FROM campaign WHERE room_id = 'r1'"))
        }

    @Test
    fun `a campaign whose room was deleted stays with its owner after a restart`() =
        runTest {
            a.addCampaign("room")
            val first = list(a)
            settle()
            // sent as an own one for a moment, then it became a room and its document was marked deleted
            a.exec("UPDATE campaign SET room_id = 'r1', room_owner = 1 WHERE id = 'room'")
            settle()
            a.exec("UPDATE campaign SET room_id = NULL, room_owner = 0 WHERE id = 'room'")
            settle()
            first.cancel()

            list(a)
            list(b)
            settle()

            assertEquals("Campaign room", a.text("SELECT name FROM campaign WHERE id = 'room'"))
            assertEquals("Campaign room", b.text("SELECT name FROM campaign WHERE id = 'room'"))
        }

    @Test
    fun `a room deleted while the sync was off leaves its campaign too`() =
        runTest {
            a.addCampaign("room")
            val first = list(a)
            settle()
            a.exec("UPDATE campaign SET room_id = 'r1', room_owner = 1 WHERE id = 'room'")
            settle()
            first.cancel()
            a.exec("UPDATE campaign SET room_id = NULL, room_owner = 0 WHERE id = 'room'")

            list(a)
            settle()

            assertEquals("Campaign room", a.text("SELECT name FROM campaign WHERE id = 'room'"))
        }

    @Test
    fun `a campaign deleted while the sync was off goes at the next start`() =
        runTest {
            a.addCampaign("second")
            val first = list(a)
            list(b)
            settle()
            first.cancel()
            a.exec("DELETE FROM campaign WHERE id = 'second'")

            list(a)
            settle()

            assertNull(a.text("SELECT name FROM campaign WHERE id = 'second'"))
            assertNull(b.text("SELECT name FROM campaign WHERE id = 'second'"))
        }

    @Test
    fun `a rename made while the sync was off is not undone by the cache`() =
        runTest {
            val first = list(a)
            list(b)
            settle()
            first.cancel()
            a.exec("UPDATE campaign SET name = 'Offline' WHERE id = ?", OWN)

            list(a)
            settle()

            assertEquals("Offline", a.text("SELECT name FROM campaign WHERE id = ?", OWN))
            assertEquals("Offline", b.text("SELECT name FROM campaign WHERE id = ?", OWN))
        }

    @Test
    fun `a rename on one phone reaches the other`() =
        runTest {
            list(a)
            list(b)
            settle()
            b.exec("UPDATE campaign SET name = 'Renamed' WHERE id = ?", OWN)
            settle()

            assertEquals("Renamed", a.text("SELECT name FROM campaign WHERE id = ?", OWN))
        }

    private fun SyncPeer.ownEngine() = engine("$CAMPAIGNS/$OWN", OWN_TABLES)

    private fun SyncPeer.memberId(name: String): String? = text("SELECT id FROM party_member WHERE name = ?", name)

    private fun SyncPeer.addCampaign(id: String) =
        exec(
            "INSERT INTO campaign(id, name, status, created_at, last_opened_at) VALUES (?, ?, 'LIVE', 0, 0)",
            id,
            "Campaign $id",
        )

    private fun SyncPeer.addSheet(
        member: String,
        gold: Int,
    ) = exec(
        "INSERT INTO character_sheet(party_member_id, coin_gold, campaign_id) VALUES (${memberId(member)}, $gold, ?)",
        campaignId,
    )

    private companion object {
        const val OWN = "own"
        const val UID = "uid-me"
        const val CAMPAIGNS = "users/$UID/campaigns"
        const val SHEETS = "users/$UID/sheets/test"
    }
}
