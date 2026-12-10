package com.lyrismet.incadent.feature.campaign.data.remote.sync

import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// the evening of DESIGN.md "Оценка реалистичности": 5 players, about 600 writes and 4500 reads in all
class SyncQuotaTest {
    @Test
    fun `an evening of five players stays within the estimate`() =
        runTest {
            val server = FakeServer()
            val peers = (1..PLAYERS).map { SyncPeer(server, "p$it") }
            val host = peers.first()
            // a campaign of about 300 records the room starts from
            repeat(SESSIONS) { host.addSession("Day $it") }
            repeat(NPCS) { host.addNpc("Npc $it") }
            repeat(PLACES) { host.addPlace("Place $it") }
            repeat(OLD_NOTES) { host.addNote("Day ${it % SESSIONS}", "old note $it") }
            peers.forEach { peer -> backgroundScope.launch { peer.engine().run() } }
            settle()
            val uploaded = server.writes

            repeat(NOTES_PER_PLAYER) { n ->
                peers.forEach { peer ->
                    peer.addNote("Day 0", "")
                    val key = peer.text("SELECT origin_id FROM session_entry WHERE body = '' ORDER BY id DESC")
                    // typed faster than the push delay of the app, so a note goes out once
                    repeat(KEYSTROKES) { k ->
                        peer.exec(
                            "UPDATE session_entry SET body = ? WHERE origin_id = ?",
                            "note $n ${peer.campaignId} $k",
                            key,
                        )
                        advanceTimeBy(KEYSTROKE_MS)
                    }
                }
                settle()
            }
            repeat(CODEX_EDITS_PER_PLAYER) { n ->
                peers.forEach { peer ->
                    peer.exec(
                        "UPDATE npc SET description = ? WHERE name = ?",
                        "seen by ${peer.campaignId} $n",
                        "Npc $n",
                    )
                }
                settle()
            }

            val writes = server.writes - uploaded
            val reads = peers.sumOf { it.remote.reads }
            assertTrue(writes <= MAX_WRITES, "writes $writes")
            assertTrue(reads <= MAX_READS, "reads $reads")
            val notes = PLAYERS * NOTES_PER_PLAYER + OLD_NOTES
            peers.forEach { assertEquals(notes.toString(), it.text("SELECT count(*) FROM session_entry")) }
        }

    private companion object {
        const val PLAYERS = 5
        const val SESSIONS = 10
        const val NPCS = 60
        const val PLACES = 40
        const val OLD_NOTES = 190
        const val NOTES_PER_PLAYER = 60
        const val CODEX_EDITS_PER_PLAYER = 20
        const val KEYSTROKES = 5
        const val KEYSTROKE_MS = 300L
        const val MAX_WRITES = 600
        const val MAX_READS = 4_500
    }
}
