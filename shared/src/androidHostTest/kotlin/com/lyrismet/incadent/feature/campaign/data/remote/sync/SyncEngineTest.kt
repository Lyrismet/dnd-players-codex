package com.lyrismet.incadent.feature.campaign.data.remote.sync

import com.lyrismet.incadent.feature.campaign.data.remote.RecordWrite
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SyncEngineTest {
    private val server = FakeServer()
    private val a = SyncPeer(server, "a")
    private val b = SyncPeer(server, "b")

    private fun TestScope.start(peer: SyncPeer): Job = backgroundScope.launch { peer.engine().run() }

    @Test
    fun `notes codex and party of one copy reach the other`() =
        runTest {
            a.addSession("Day 1")
            a.addNpc("Bob")
            a.addPlace("Inn")
            a.exec(
                "INSERT INTO npc_location(npc_id, location_id) VALUES " +
                    "((SELECT id FROM npc WHERE name = 'Bob'), (SELECT id FROM location WHERE name = 'Inn'))",
            )
            a.addMember("Lira", hp = 20)
            a.addNote("Day 1", "met @[Bob|n:${a.npcId("Bob")}] at the inn")
            start(a)
            start(b)
            settle()

            assertEquals("met @[Bob|n:${b.npcId("Bob")}] at the inn", b.text("SELECT body FROM session_entry"))
            assertEquals("Day 1", b.text("SELECT title FROM session_note WHERE campaign_id = 'b'"))
            assertEquals(
                "Inn",
                b.text(
                    "SELECT l.name FROM npc_location nl JOIN location l ON l.id = nl.location_id " +
                        "JOIN npc n ON n.id = nl.npc_id WHERE n.name = 'Bob'",
                ),
            )
            assertEquals("20", b.text("SELECT hp_current FROM party_member WHERE name = 'Lira'"))
            assertEquals("uid-a", b.text("SELECT author_uid FROM session_entry"))
        }

    @Test
    fun `an edit on the other copy comes back the same way`() =
        runTest {
            a.addNpc("Bob")
            start(a)
            start(b)
            settle()
            b.exec("UPDATE npc SET description = 'a smith' WHERE name = 'Bob'")
            settle()

            assertEquals("a smith", a.text("SELECT description FROM npc WHERE name = 'Bob'"))
        }

    @Test
    fun `an edit goes out under the editor and the other copy keeps the replaced values`() =
        runTest {
            a.addNpc("Bob")
            start(a)
            start(b)
            settle()
            assertEquals("", b.text("SELECT edited_by FROM npc WHERE name = 'Bob'"))

            b.exec("UPDATE npc SET description = 'a smith' WHERE name = 'Bob'")
            settle()

            assertEquals("uid-b", a.text("SELECT edited_by FROM npc WHERE name = 'Bob'"))
            assertEquals("{\"description\":\"\"}", a.text("SELECT previous_fields FROM npc WHERE name = 'Bob'"))
        }

    @Test
    fun `a new record is not an edit`() =
        runTest {
            start(a)
            start(b)
            settle()
            a.addNpc("Bob")
            settle()

            assertEquals("", b.text("SELECT edited_by FROM npc WHERE name = 'Bob'"))
        }

    @Test
    fun `an own edit on top of another one clears the other editor`() =
        runTest {
            a.addNpc("Bob")
            start(a)
            start(b)
            settle()
            b.exec("UPDATE npc SET description = 'a smith' WHERE name = 'Bob'")
            settle()
            // the trigger stamps the wall clock in milliseconds, a loaded machine may run both edits in one
            Thread.sleep(SAME_MILLISECOND_GAP)
            a.exec("UPDATE npc SET description = 'a baker' WHERE name = 'Bob'")
            settle()

            assertEquals("uid-a", a.text("SELECT edited_by FROM npc WHERE name = 'Bob'"))
        }

    @Test
    fun `a note that arrives before its record waits and then reads its mention`() =
        runTest {
            start(b)
            server.commit(
                ROOM_SESSIONS,
                sessionDoc(),
            )
            server.commit(
                ROOM_NOTES,
                noteDoc("hi @[Bob|n:~k1]"),
            )
            settle()
            assertEquals("hi @[Bob|n:~k1]", b.body("e1"))

            server.commit(
                ROOM_NPCS,
                record(
                    "k1",
                    "name" to "Bob",
                    "status" to "FRIEND",
                    "description" to "",
                ),
            )
            settle()

            assertEquals("hi @[Bob|n:${b.npcId("Bob")}]", b.body("e1"))
        }

    @Test
    fun `a note waits for its session to arrive`() =
        runTest {
            start(b)
            server.commit(
                ROOM_NOTES,
                noteDoc("late"),
            )
            settle()
            assertNull(b.body("e1"))

            server.commit(
                ROOM_SESSIONS,
                sessionDoc(),
            )
            settle()

            assertEquals("late", b.body("e1"))
        }

    @Test
    fun `the last edit wins and the replaced body stays as the previous version`() =
        runTest {
            a.addSession("Day 1")
            a.addNote("Day 1", "start")
            start(a)
            start(b)
            settle()
            val key = assertNotNull(a.text("SELECT origin_id FROM session_entry"))

            b.remote.online.value = false
            b.exec("UPDATE session_entry SET body = 'from B', updated_at = 2000000000000 WHERE origin_id = ?", key)
            settle()
            a.exec("UPDATE session_entry SET body = 'from A', updated_at = 2000000000001 WHERE origin_id = ?", key)
            settle()
            b.remote.online.value = true
            settle()

            assertEquals("from A", a.body(key))
            assertEquals("from A", b.body(key))
            assertEquals("from B", b.text("SELECT previous_body FROM session_entry WHERE origin_id = ?", key))
        }

    @Test
    fun `edits made offline leave after a restart and nothing is lost`() =
        runTest {
            a.addSession("Day 1")
            start(a)
            val first = start(b)
            settle()

            b.remote.online.value = false
            b.addNote("Day 1", "written offline")
            settle()
            first.cancel()
            settle()
            // the phone was off while this was written
            b.addNpc("Mira")
            assertEquals(1, b.remote.unsent)

            b.remote.online.value = true
            start(b)
            settle()

            assertEquals(0, b.remote.unsent)
            assertEquals("written offline", a.text("SELECT body FROM session_entry"))
            assertNotNull(a.npcId("Mira"))
        }

    @Test
    fun `hit points changed while the engine was stopped go out after the restart`() =
        runTest {
            a.addMember("Lira", hp = 20)
            start(a)
            val first = start(b)
            settle()
            first.cancel()
            settle()

            b.exec("UPDATE party_member SET hp_current = 15 WHERE name = 'Lira'")
            start(b)
            settle()

            assertEquals("15", b.text("SELECT hp_current FROM party_member WHERE name = 'Lira'"))
            assertEquals("15", a.text("SELECT hp_current FROM party_member WHERE name = 'Lira'"))
        }

    @Test
    fun `unsent hit points survive a newer edit of the same card`() =
        runTest {
            a.addMember("Lira", hp = 20)
            start(a)
            start(b)
            settle()

            a.exec("UPDATE party_member SET description = 'tall', updated_at = 2000000000000 WHERE name = 'Lira'")
            advanceTimeBy(EARLY_MS)
            // the card of a arrives while this change still waits for the push delay
            b.exec("UPDATE party_member SET hp_current = 15 WHERE name = 'Lira'")
            settle()

            assertEquals("15", b.text("SELECT hp_current FROM party_member WHERE name = 'Lira'"))
            assertEquals("15", a.text("SELECT hp_current FROM party_member WHERE name = 'Lira'"))
            assertEquals("tall", b.text("SELECT description FROM party_member WHERE name = 'Lira'"))
        }

    @Test
    fun `hit points changed on two phones at once add up`() =
        runTest {
            a.addMember("Lira", hp = 20)
            start(a)
            start(b)
            settle()

            a.remote.online.value = false
            b.remote.online.value = false
            a.exec("UPDATE party_member SET hp_current = 15 WHERE name = 'Lira'")
            b.exec("UPDATE party_member SET hp_current = 17 WHERE name = 'Lira'")
            settle()
            a.remote.online.value = true
            b.remote.online.value = true
            settle()

            assertEquals("12", a.text("SELECT hp_current FROM party_member WHERE name = 'Lira'"))
            assertEquals("12", b.text("SELECT hp_current FROM party_member WHERE name = 'Lira'"))
        }

    @Test
    fun `a soft delete reaches the other copy`() =
        runTest {
            a.addNpc("Bob")
            start(a)
            start(b)
            settle()

            a.exec("UPDATE npc SET deleted = 1 WHERE name = 'Bob'")
            settle()

            assertEquals("1", b.text("SELECT deleted FROM npc WHERE name = 'Bob'"))
        }

    private fun sessionDoc() = record("s1", "title" to "Day 1", "sessionDate" to "2026-12-01T19:00", "createdAt" to "0")

    private fun noteDoc(body: String) =
        record(
            "e1",
            "sessionNoteId" to "s1",
            "createdAt" to "2026-12-01T19:05",
            "body" to body,
            "authorUid" to "uid-a",
        )

    private fun record(
        key: String,
        vararg fields: Pair<String, String>,
    ) = RecordWrite(
        key,
        fields.associate { (name, value) -> name to JsonPrimitive(value) } + ("updatedAt" to JsonPrimitive(UPDATED)) +
            ("deleted" to JsonPrimitive(0)),
    )

    private companion object {
        const val EARLY_MS = 2_000L
        const val ROOM_SESSIONS = "${SyncPeer.ROOM}/sessions"
        const val ROOM_NOTES = "${SyncPeer.ROOM}/notes"
        const val ROOM_NPCS = "${SyncPeer.ROOM}/npcs"
        const val UPDATED = 1_700_000_000_000L
    }
}

private const val SAME_MILLISECOND_GAP = 5L
