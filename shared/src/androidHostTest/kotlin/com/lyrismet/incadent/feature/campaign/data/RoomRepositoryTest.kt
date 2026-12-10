package com.lyrismet.incadent.feature.campaign.data

import com.lyrismet.incadent.core.portrait.ImageCompressor
import com.lyrismet.incadent.feature.campaign.data.remote.CodeLookup
import com.lyrismet.incadent.feature.campaign.data.remote.FakeAuthRepository
import com.lyrismet.incadent.feature.campaign.data.remote.NewRoom
import com.lyrismet.incadent.feature.campaign.data.remote.RemoteRoomSource
import com.lyrismet.incadent.feature.campaign.data.remote.RoomMember
import com.lyrismet.incadent.feature.campaign.data.remote.RoomWrite
import com.lyrismet.incadent.feature.campaign.data.remote.TestAccount
import com.lyrismet.incadent.feature.campaign.domain.model.CreateRoomResult
import com.lyrismet.incadent.feature.campaign.domain.model.MyCharacter
import com.lyrismet.incadent.feature.campaign.domain.repository.SyncRepository
import com.lyrismet.incadent.persistence.TestDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

// a room and its campaign on this device come and go together, and a campaign keeps one "я"
class RoomRepositoryTest {
    private val db = TestDatabase()
    private val remote = ScriptedRoomSource()
    private val repository =
        RoomRepositoryImpl(
            db.database,
            FakeAuthRepository().also { it.account.value = TestAccount },
            remote,
            NoSync,
            db.current,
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
}

private object NoSync : SyncRepository {
    override suspend fun syncRoom(
        campaignId: String,
        roomId: String,
    ) = Unit
}

private class ScriptedRoomSource : RemoteRoomSource {
    var answer: () -> RoomWrite = { RoomWrite.DONE }
    val created = mutableListOf<NewRoom>()

    override suspend fun create(room: NewRoom): RoomWrite = answer().also { if (it == RoomWrite.DONE) created += room }

    override suspend fun findCode(code: String): CodeLookup = CodeLookup.Missing

    override suspend fun join(
        roomId: String,
        uid: String,
        name: String,
        code: String,
    ): RoomWrite = RoomWrite.DENIED

    override suspend fun read(roomId: String): Pair<String, List<RoomMember>>? = null

    override fun observeMemberCount(roomId: String): Flow<Int?> = emptyFlow()

    override suspend fun setShowCharacter(
        roomId: String,
        uid: String,
        show: Boolean,
    ) = Unit
}
