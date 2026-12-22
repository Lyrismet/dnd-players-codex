package com.lyrismet.incadent.feature.campaign.data

import com.lyrismet.incadent.core.portrait.ImageCompressor
import com.lyrismet.incadent.core.preferences.AppPreferencesRepositoryImpl
import com.lyrismet.incadent.feature.campaign.data.remote.CodeLookup
import com.lyrismet.incadent.feature.campaign.data.remote.FakeAuthRepository
import com.lyrismet.incadent.feature.campaign.data.remote.FakeSyncRepository
import com.lyrismet.incadent.feature.campaign.data.remote.NewRoom
import com.lyrismet.incadent.feature.campaign.data.remote.RemoteRoom
import com.lyrismet.incadent.feature.campaign.data.remote.RemoteRoomSource
import com.lyrismet.incadent.feature.campaign.data.remote.RoomMember
import com.lyrismet.incadent.feature.campaign.data.remote.RoomWrite
import com.lyrismet.incadent.feature.campaign.data.remote.TestAccount
import com.lyrismet.incadent.feature.campaign.domain.model.CreateRoomResult
import com.lyrismet.incadent.feature.campaign.domain.model.FormerCard
import com.lyrismet.incadent.feature.campaign.domain.model.JoinRoomResult
import com.lyrismet.incadent.feature.campaign.domain.model.MyCharacter
import com.lyrismet.incadent.feature.campaign.domain.model.RoomActionResult
import com.lyrismet.incadent.feature.campaign.domain.model.RoomLink
import com.lyrismet.incadent.feature.campaign.domain.model.RoomSetting
import com.lyrismet.incadent.feature.codex.data.PartyRepositoryImpl
import com.lyrismet.incadent.feature.codex.domain.model.PartyPresence
import com.lyrismet.incadent.feature.codex.domain.repository.CharacterPlayer
import com.lyrismet.incadent.feature.codex.domain.repository.CharacterPlayers
import com.lyrismet.incadent.persistence.TestDatabase
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

// a room and its campaign on this device come and go together, and a campaign keeps one "я"
class RoomRepositoryTest {
    private val db = TestDatabase()
    private val remote = ScriptedRoomSource()
    private val sync = FakeSyncRepository()
    private val campaigns = CampaignRepositoryImpl(db.database, db.current, AppPreferencesRepositoryImpl(MapSettings()))
    private val repository =
        RoomRepositoryImpl(
            db.database,
            FakeAuthRepository().also { it.account.value = TestAccount },
            remote,
            sync,
            db.current,
            campaigns,
            ImageCompressor(),
        )

    private fun campaignCount() =
        db.database.campaignQueries
            .selectSummaries()
            .executeAsList()
            .size

    @Test
    fun `a room the server does not take leaves no campaign behind`() =
        runTest {
            val before = campaignCount()
            remote.answer = { RoomWrite.OFFLINE }
            assertEquals(CreateRoomResult.Offline, repository.create("Пепел"))
            remote.answer = { error("server gone") }
            assertFailsWith<IllegalStateException> { repository.create("Пепел") }
            assertEquals(before, campaignCount())
        }

    @Test
    fun `a made room is a campaign of this device bound to it`() =
        runTest {
            remote.answer = { RoomWrite.DONE }
            val made = assertIs<CreateRoomResult.Created>(repository.create("Пепел"))
            val room =
                db.database.campaignQueries
                    .selectRoomId(made.campaignId)
                    .executeAsOne()
                    .room_id
            assertEquals(remote.created.single().roomId, room)
        }

    private suspend fun madeRoom(): String = assertIs<CreateRoomResult.Created>(repository.create("Пепел")).campaignId

    @Test
    fun `a deleted room leaves its campaign on the device as a local one`() =
        runTest {
            val campaign = madeRoom()
            remote.answer = { RoomWrite.OFFLINE }
            assertEquals(RoomActionResult.OFFLINE, repository.delete(campaign))
            assertNotNull(roomOf(campaign))

            remote.answer = { RoomWrite.DONE }
            assertEquals(RoomActionResult.DONE, repository.delete(campaign))
            assertNull(roomOf(campaign))
        }

    @Test
    fun `a refused purge date does not undo the deletion and the notice never reaches the owner`() =
        runTest {
            val campaign = madeRoom()
            remote.stamping = {
                // the room listener reports the deletion while the dates are still being stamped
                db.database.campaignQueries.markRoomGone(1, campaign)
                RoomWrite.DENIED
            }
            assertEquals(RoomActionResult.DONE, repository.delete(campaign))
            val row =
                db.database.campaignQueries
                    .selectRoomId(campaign)
                    .executeAsOne()
            assertNull(row.room_id)
            assertNull(row.room_gone_at)
        }

    private fun roomOf(campaignId: String) =
        db.database.campaignQueries
            .selectRoomId(campaignId)
            .executeAsOne()
            .room_id

    @Test
    fun `an excluded member cannot come back with the old code`() =
        runTest {
            val campaign = madeRoom()
            assertEquals(RoomActionResult.DONE, repository.exclude(campaign, "lena"))
            assertEquals(1, remote.resets)
            assertEquals(listOf("lena"), remote.removed)
        }

    @Test
    fun `a code that could not be swapped after an exclusion is reported`() =
        runTest {
            val campaign = madeRoom()
            remote.resetAnswer = RoomWrite.OFFLINE
            assertEquals(RoomActionResult.OFFLINE, repository.exclude(campaign, "lena"))
        }

    @Test
    fun `leaving takes this account out of the room`() =
        runTest {
            assertEquals(RoomActionResult.DONE, repository.leave(madeRoom()))
            assertEquals(listOf(TestAccount.uid), remote.removed)
        }

    @Test
    fun `the open room is told which record is my character`() =
        runTest {
            val campaign = madeRoom()
            db.current.open(campaign)
            repository.addMyCharacter(campaign, MyCharacter("Мира", "", "", 3, 21))
            val sync = backgroundScope.launch { repository.syncOpenRoom() }
            val sent = remote.keys.first { it.isNotEmpty() }.single()
            sync.cancel()
            val mine =
                db.database.partyMemberQueries
                    .selectAll(campaign)
                    .executeAsList()
                    .single()
            assertEquals(mine.origin_id, sent)
        }

    @Test
    fun `the room lists the owner first and those who left last`() =
        runTest {
            val campaign = madeRoom()
            remote.room.value =
                RemoteRoom(
                    ownerUid = "boss",
                    code = "ABC234",
                    codeExpiresAt = 1,
                    members = listOf(RoomMember(TestAccount.uid, "Я"), RoomMember("boss", "Аня")),
                    // someone who left and came back is listed once
                    former = listOf(RoomMember("boss", "Аня"), RoomMember("gone", "Оля")),
                )

            val room = assertNotNull(repository.observeRoom(campaign).first())

            assertEquals(listOf("boss", TestAccount.uid, "gone"), room.members.map { it.uid })
            assertEquals(2, room.memberCount)
            assertFalse(room.isOwner)
        }

    @Test
    fun `the characters of others are reported with whether they are hidden`() =
        runTest {
            db.current.open(madeRoom())
            remote.room.value =
                RemoteRoom(
                    ownerUid = TestAccount.uid,
                    code = "ABC234",
                    codeExpiresAt = 1,
                    members =
                        listOf(
                            RoomMember(TestAccount.uid, "Я", characterKey = "mine", showCharacter = false),
                            RoomMember("lena", "Лена", characterKey = "lenas", showCharacter = false),
                            RoomMember("dima", "Дима", characterKey = "dimas"),
                        ),
                    former = emptyList(),
                )

            val hidden = CharacterPlayersImpl(repository, db.current).observePlayers().first { it.isNotEmpty() }

            assertEquals(
                mapOf(
                    "lenas" to CharacterPlayer("Лена", hidden = true),
                    "dimas" to CharacterPlayer("Дима", hidden = false),
                ),
                hidden,
            )
        }

    @Test
    fun `the party list marks a hidden character with its player`() =
        runTest {
            val campaign = TestDatabase.FIRST_CAMPAIGN
            db.current.open(campaign)
            repository.addMyCharacter(campaign, MyCharacter("Мира", "", "", 3, 21))
            val key =
                db.database.partyMemberQueries
                    .selectAll(campaign)
                    .executeAsList()
                    .single()
                    .origin_id
            val hidden =
                object : CharacterPlayers {
                    override fun observePlayers() = flowOf(mapOf(key to CharacterPlayer("Лена", hidden = true)))
                }

            val party = PartyRepositoryImpl(db.database, db.current, hidden).observeAll().first()

            assertEquals("Лена", party.single().hiddenPlayer)
        }

    @Test
    fun `a hero of another player shows the player's name`() =
        runTest {
            val campaign = TestDatabase.FIRST_CAMPAIGN
            db.current.open(campaign)
            db.database.partyMemberQueries.insert(
                "Торин",
                "",
                "",
                "",
                null,
                "",
                false,
                PartyPresence.IN,
                null,
                null,
                "",
                null,
                null,
                campaign,
                "dimas",
                "",
                null,
                "",
            )
            val players =
                object : CharacterPlayers {
                    override fun observePlayers() = flowOf(mapOf("dimas" to CharacterPlayer("Дима", hidden = false)))
                }

            val party = PartyRepositoryImpl(db.database, db.current, players).observeAll().first()

            assertEquals("Дима", party.single().playerName)
            assertNull(party.single().hiddenPlayer)
        }

    @Test
    fun `a second hero of mine takes the mark from the first`() =
        runTest {
            val campaign = TestDatabase.FIRST_CAMPAIGN
            repository.addMyCharacter(campaign, MyCharacter("Мира", "", "", 3, 21))
            repository.addMyCharacter(campaign, MyCharacter("Мира 2", "", "", null, null))
            val mine =
                db.database.partyMemberQueries
                    .selectAll(campaign)
                    .executeAsList()
                    .filter { it.is_player_character }
            assertEquals(listOf("Мира 2"), mine.map { it.name })
        }

    @Test
    fun `a member back in the room is shown the card left behind`() =
        runTest {
            remote.lookup = CodeLookup.Found("r9")
            remote.former = RoomMember(TestAccount.uid, "Аня", characterKey = "mira")
            val joined = assertIs<JoinRoomResult.Joined>(repository.join("H7QM2P"))
            assertEquals(FormerCard("mira", "Аня"), joined.card)
        }

    @Test
    fun `a member already in the room is not taken for a returning one`() =
        runTest {
            remote.lookup = CodeLookup.Found("r9")
            remote.joined = true
            remote.former = RoomMember(TestAccount.uid, "Аня", characterKey = "mira")
            assertNull(assertIs<JoinRoomResult.Joined>(repository.join("H7QM2P")).card)
        }

    @Test
    fun `the copy of a deleted room is not synced`() =
        runTest {
            val campaign = madeRoom()
            db.current.open(campaign)
            repository.addMyCharacter(campaign, MyCharacter("Мира", "", "", 3, 21))
            db.database.campaignQueries.markRoomGone(1, campaign)
            val running = backgroundScope.launch { repository.syncOpenRoom() }
            // the open room publishes its key from the database thread, a real moment is given to it
            withContext(Dispatchers.Default) { delay(1.seconds) }
            running.cancel()
            assertTrue(remote.keys.value.isEmpty())
        }

    @Test
    fun `taking the old card back makes it mine and clears the trace`() =
        runTest {
            val campaign = madeRoom()
            repository.addMyCharacter(campaign, MyCharacter("Новая", "", "", 1, 8))
            val party = PartyRepositoryImpl(db.database, db.current, CharacterPlayers.None)
            db.current.open(campaign)
            val old =
                party.upsert(
                    party.observeAll().first().single().copy(
                        id = 0,
                        name = "Мира",
                        isPlayerCharacter = false,
                        originId = "mira",
                    ),
                )
            repository.reclaimCharacter(campaign, old)
            val mine =
                db.database.partyMemberQueries
                    .selectAll(campaign)
                    .executeAsList()
                    .filter { it.is_player_character }
            assertEquals(listOf("Мира"), mine.map { it.name })
            assertEquals(listOf(TestAccount.uid), remote.cleared)
        }

    @Test
    fun `a copy of a deleted room goes once its days run out`() =
        runTest {
            val fresh = madeRoom()
            val old = madeRoom()
            db.database.campaignQueries.markRoomGone(0, old)
            db.database.campaignQueries.markRoomGone(Long.MAX_VALUE / 2, fresh)
            val sync = backgroundScope.launch { repository.syncOpenRoom() }
            val left = campaigns.observeAll().first { all -> all.none { it.id == old } }
            sync.cancel()
            assertTrue(left.any { it.id == fresh })
        }
}

private class ScriptedRoomSource : RemoteRoomSource {
    var answer: () -> RoomWrite = { RoomWrite.DONE }
    val created = mutableListOf<NewRoom>()

    override suspend fun create(room: NewRoom): RoomWrite = answer().also { if (it == RoomWrite.DONE) created += room }

    var lookup: CodeLookup = CodeLookup.Missing
    var joined = false

    override suspend fun findCode(code: String): CodeLookup = lookup

    override suspend fun join(
        roomId: String,
        uid: String,
        name: String,
        code: String,
    ): RoomWrite = if (lookup is CodeLookup.Found) RoomWrite.DONE.also { joined = true } else RoomWrite.DENIED

    override suspend fun read(roomId: String): Pair<String, List<RoomMember>>? =
        if (joined) "Пепел" to emptyList() else null

    override fun observeMemberCount(roomId: String): Flow<Int?> = emptyFlow()

    val room = MutableStateFlow<RemoteRoom?>(null)
    var resets = 0
    var resetAnswer: RoomWrite? = null
    val removed = mutableListOf<String>()
    val keys = MutableStateFlow(emptyList<String>())

    override fun observe(roomId: String): Flow<RemoteRoom?> = room

    override suspend fun rename(
        roomId: String,
        name: String,
    ): RoomWrite = answer()

    override fun observeLink(roomId: String): Flow<RoomLink> = emptyFlow()

    var former: RoomMember? = null
    val cleared = mutableListOf<String>()

    override suspend fun readFormer(
        roomId: String,
        uid: String,
    ): RoomMember? = former

    override suspend fun clearFormer(
        roomId: String,
        uid: String,
    ) {
        cleared += uid
    }

    override suspend fun setSetting(
        roomId: String,
        uid: String,
        setting: RoomSetting,
        on: Boolean,
    ) = Unit

    override suspend fun setCharacterKey(
        roomId: String,
        uid: String,
        key: String,
    ) {
        keys.value += key
    }

    override suspend fun remove(
        roomId: String,
        uid: String,
    ): RoomWrite = answer().also { removed += uid }

    override suspend fun resetCode(
        roomId: String,
        code: String,
        expiresAt: Long,
    ): RoomWrite = (resetAnswer ?: answer()).also { resets++ }

    override suspend fun delete(roomId: String): RoomWrite = answer()

    var stamping: suspend () -> RoomWrite = { RoomWrite.DONE }

    override suspend fun stampPurge(
        roomId: String,
        collections: List<String>,
    ): RoomWrite = stamping()
}
