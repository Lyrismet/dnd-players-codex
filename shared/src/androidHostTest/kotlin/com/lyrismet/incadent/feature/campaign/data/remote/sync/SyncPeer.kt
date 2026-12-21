package com.lyrismet.incadent.feature.campaign.data.remote.sync

import app.cash.sqldelight.db.QueryResult
import com.lyrismet.incadent.persistence.TestDatabase
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent

/** one player's phone in a test room - its own database and its own Firestore cache on the shared [server] */
internal class SyncPeer(
    server: FakeServer,
    val campaignId: String,
    private val uid: String = "uid-$campaignId",
) {
    val db = TestDatabase(campaignId)
    val remote = FakeDevice(server)
    val memory = MapSettings()

    fun engine(
        root: String = ROOM,
        tables: List<SyncTable> = SYNC_TABLES,
    ) = SyncEngine(db.database, db.driver, remote, root, campaignId, uid, tables)

    /** the account's list of own campaigns on this phone, a deleted campaign goes with its rows */
    fun library(
        path: String,
        isMember: suspend (String) -> Boolean = { true },
    ) = SyncLibrary(db.database, remote, path, memory, isMember) { id -> db.database.campaignQueries.deleteById(id) }

    /** runs [sql] with `?` bound to [args] and tells the open queries, as a repository write would */
    fun exec(
        sql: String,
        vararg args: String?,
    ) {
        db.driver.execute(null, sql, args.size) { args.forEachIndexed { i, arg -> bindString(i, arg) } }
        db.driver.notifyListeners(*watched(OWN_TABLES), "campaign")
    }

    fun text(
        sql: String,
        vararg args: String?,
    ): String? =
        db.driver
            .executeQuery(
                null,
                sql,
                { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getString(0) else null) },
                args.size,
            ) { args.forEachIndexed { i, arg -> bindString(i, arg) } }
            .value

    fun addSession(title: String) =
        exec(
            "INSERT INTO session_note(title, session_date, created_at, campaign_id) VALUES (?, '2026-12-01T19:00', 0, ?)",
            title,
            campaignId,
        )

    fun addNote(
        session: String,
        body: String,
    ) = exec(
        "INSERT INTO session_entry(session_note_id, created_at, body) " +
            "VALUES ((SELECT id FROM session_note WHERE title = ?), '2026-12-01T19:05', ?)",
        session,
        body,
    )

    fun addNpc(name: String) =
        exec("INSERT INTO npc(name, status, description, campaign_id) VALUES (?, 'FRIEND', '', ?)", name, campaignId)

    fun addPlace(name: String) =
        exec("INSERT INTO location(name, description, campaign_id) VALUES (?, '', ?)", name, campaignId)

    fun addMember(
        name: String,
        hp: Int,
    ) = exec(
        "INSERT INTO party_member(name, hp_max, hp_current, campaign_id) VALUES (?, $hp, $hp, ?)",
        name,
        campaignId,
    )

    fun npcId(name: String): String? = text("SELECT id FROM npc WHERE name = ?", name)

    fun body(noteKey: String): String? = text("SELECT body FROM session_entry WHERE origin_id = ?", noteKey)

    companion object {
        const val ROOM = "rooms/test"
    }
}

// background work never counts as busy, so time is moved past the push delay instead of waiting for idle
internal fun TestScope.settle() {
    advanceTimeBy(SETTLE_MS)
    runCurrent()
}

private const val SETTLE_MS = 5_000L
