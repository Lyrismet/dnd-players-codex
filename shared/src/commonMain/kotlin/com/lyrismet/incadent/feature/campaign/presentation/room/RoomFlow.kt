package com.lyrismet.incadent.feature.campaign.presentation.room

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lyrismet.incadent.feature.campaign.domain.model.CreateRoomResult
import com.lyrismet.incadent.feature.campaign.domain.model.JoinRoomResult
import com.lyrismet.incadent.feature.campaign.domain.model.MyCharacter
import com.lyrismet.incadent.feature.campaign.domain.model.RoomSetting
import com.lyrismet.incadent.feature.campaign.domain.model.SignInResult
import com.lyrismet.incadent.feature.campaign.domain.repository.AuthRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.RoomRepository
import com.lyrismet.incadent.feature.campaign.domain.room.ROOM_CODE_LENGTH
import com.lyrismet.incadent.feature.campaign.domain.room.normalizeRoomCode
import com.lyrismet.incadent.feature.campaign.domain.room.roomCodeDaysLeft
import com.lyrismet.incadent.feature.campaign.presentation.sheet.CampaignSourceItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** where a code check stands, the typed code stays through every answer */
enum class JoinStatus { TYPING, CHECKING, NOT_FOUND, FULL, OFFLINE }

/** what went wrong with a new room, shown under the form */
enum class CreateError { OFFLINE, FAILED }

/** the short character form of the "Ваш персонаж" sheet, numbers as typed */
data class CharacterForm(
    val name: String = "",
    val characterClass: String = "",
    val race: String = "",
    val level: Int? = null,
    val hpMax: Int? = null,
) {
    val canSave: Boolean get() = name.isNotBlank()
}

/** the open room sheet - one step of creating, joining or meeting the party */
sealed interface RoomSheet {
    data class SignIn(
        val busy: Boolean = false,
        val failed: Boolean = false,
    ) : RoomSheet

    data class Create(
        val fromCampaign: Boolean = false,
        val name: String = "",
        val sources: List<CampaignSourceItem> = emptyList(),
        val sourceId: String? = null,
        val busy: Boolean = false,
        val error: CreateError? = null,
    ) : RoomSheet {
        val canCreate: Boolean get() = !busy && name.isNotBlank() && (!fromCampaign || sourceId != null)
    }

    data class Created(
        val name: String,
        val code: String,
        val daysLeft: Int,
    ) : RoomSheet

    data class Join(
        val code: String = "",
        val status: JoinStatus = JoinStatus.TYPING,
    ) : RoomSheet {
        val canJoin: Boolean get() = code.length == ROOM_CODE_LENGTH && status != JoinStatus.CHECKING
    }

    data class Joined(
        val name: String,
        val others: List<String>,
        val showCharacter: Boolean,
    ) : RoomSheet

    /** [form] is open once "Создать персонажа" is pressed */
    data class Character(
        val name: String,
        val others: List<String>,
        val showCharacter: Boolean,
        val form: CharacterForm? = null,
    ) : RoomSheet
}

/** a sheet that is making or checking something stays until it finishes */
val RoomSheet.holdsOpen: Boolean
    get() = (this is RoomSheet.Create && busy) || (this is RoomSheet.Join && status == JoinStatus.CHECKING)

sealed interface RoomEvent {
    data object CreateClicked : RoomEvent

    data object JoinClicked : RoomEvent

    data object Dismissed : RoomEvent

    data object SignInClicked : RoomEvent

    data class CreateModeSelected(
        val fromCampaign: Boolean,
    ) : RoomEvent

    data class CreateNameChanged(
        val value: String,
    ) : RoomEvent

    data class CreateSourceSelected(
        val id: String,
    ) : RoomEvent

    data object CreateConfirmed : RoomEvent

    data object OpenCreatedClicked : RoomEvent

    data class CodeChanged(
        val value: String,
    ) : RoomEvent

    data object JoinConfirmed : RoomEvent

    data object ShowCharacterToggled : RoomEvent

    data object OpenJoinedClicked : RoomEvent

    data object CharacterCreateClicked : RoomEvent

    data class CharacterChanged(
        val form: CharacterForm,
    ) : RoomEvent

    data object CharacterSaved : RoomEvent

    data object CharacterLater : RoomEvent
}

/**
 * creating a room and joining one by code, sign-in first when needed - [open] makes a campaign the open one.
 * [sources] are the campaigns a room can copy, read when the create sheet opens.
 */
@OptIn(ExperimentalTime::class)
class RoomFlow(
    private val auth: AuthRepository,
    private val rooms: RoomRepository,
    private val open: suspend (String) -> Unit,
) {
    var sheet by mutableStateOf<RoomSheet?>(null)
        private set

    // the room campaign the last create or join made, what the open buttons open
    private var campaignId: String? = null

    @Suppress("CyclomaticComplexMethod")
    fun onEvent(
        event: RoomEvent,
        sources: () -> List<CampaignSourceItem>,
        scope: CoroutineScope,
    ) {
        val now = sheet
        when (event) {
            RoomEvent.CreateClicked -> sheet = RoomSheet.Create(sources = sources())
            RoomEvent.JoinClicked -> scope.launch { sheet = if (signedIn()) RoomSheet.Join() else RoomSheet.SignIn() }
            RoomEvent.Dismissed -> dismiss(now, scope)
            RoomEvent.SignInClicked -> if (now is RoomSheet.SignIn && !now.busy) signIn(scope)
            is RoomEvent.CreateModeSelected -> updateCreate { it.copy(fromCampaign = event.fromCampaign, error = null) }
            is RoomEvent.CreateNameChanged -> updateCreate { it.copy(name = event.value, error = null) }
            is RoomEvent.CreateSourceSelected ->
                updateCreate { create ->
                    val source = create.sources.firstOrNull { it.id == event.id }
                    // the room takes the campaign's name until the person types their own
                    val keepName = create.name.isNotBlank() && create.sources.none { it.name == create.name }
                    create.copy(sourceId = event.id, name = if (keepName) create.name else source?.name.orEmpty())
                }
            RoomEvent.CreateConfirmed -> (now as? RoomSheet.Create)?.takeIf { it.canCreate }?.let { create(it, scope) }
            RoomEvent.OpenCreatedClicked, RoomEvent.CharacterLater -> openAndClose(scope)
            is RoomEvent.CodeChanged ->
                (now as? RoomSheet.Join)?.takeIf { it.status != JoinStatus.CHECKING }?.let {
                    sheet = RoomSheet.Join(normalizeRoomCode(event.value))
                }
            RoomEvent.JoinConfirmed -> (now as? RoomSheet.Join)?.takeIf { it.canJoin }?.let { join(it.code, scope) }
            RoomEvent.ShowCharacterToggled -> toggleShowCharacter(now, scope)
            RoomEvent.OpenJoinedClicked ->
                (now as? RoomSheet.Joined)?.let { sheet = RoomSheet.Character(it.name, it.others, it.showCharacter) }
            RoomEvent.CharacterCreateClicked ->
                (now as? RoomSheet.Character)?.let { sheet = it.copy(form = CharacterForm()) }
            is RoomEvent.CharacterChanged -> (now as? RoomSheet.Character)?.let { sheet = it.copy(form = event.form) }
            RoomEvent.CharacterSaved -> saveCharacter(now, scope)
        }
    }

    /** a new empty room straight from the campaign create sheet, the person already chose "Вместе с отрядом" */
    fun createEmpty(
        name: String,
        scope: CoroutineScope,
    ) = create(RoomSheet.Create(name = name), scope)

    private suspend fun signedIn(): Boolean = auth.observeAccount().first() != null

    private fun dismiss(
        now: RoomSheet?,
        scope: CoroutineScope,
    ) {
        when {
            // a room being made or checked finishes first, closing would hide where it went
            now?.holdsOpen == true -> Unit
            // the person is in the room already, closing the party sheets still lands there
            now is RoomSheet.Joined || now is RoomSheet.Character -> openAndClose(scope)
            else -> sheet = null
        }
    }

    private fun updateCreate(change: (RoomSheet.Create) -> RoomSheet.Create) {
        (sheet as? RoomSheet.Create)?.takeIf { !it.busy }?.let { sheet = change(it) }
    }

    private fun signIn(scope: CoroutineScope) {
        sheet = RoomSheet.SignIn(busy = true)
        scope.launch {
            val result = runCatching { auth.signIn() }.getOrDefault(SignInResult.Failed)
            // the sheet closed while the picker was up
            if (sheet !is RoomSheet.SignIn) return@launch
            sheet =
                when (result) {
                    SignInResult.Success -> RoomSheet.Join()
                    SignInResult.Cancelled -> RoomSheet.SignIn()
                    SignInResult.Failed -> RoomSheet.SignIn(failed = true)
                }
        }
    }

    private fun create(
        form: RoomSheet.Create,
        scope: CoroutineScope,
    ) {
        sheet = form.copy(busy = true, error = null)
        scope.launch {
            val result =
                runCatching {
                    rooms.create(form.name.trim(), form.sourceId.takeIf { form.fromCampaign })
                }.getOrDefault(CreateRoomResult.Failed)
            sheet =
                when (result) {
                    is CreateRoomResult.Created -> {
                        campaignId = result.campaignId
                        val days = roomCodeDaysLeft(result.invite.expiresAt, Clock.System.now().toEpochMilliseconds())
                        RoomSheet.Created(result.name, result.invite.code, days)
                    }
                    CreateRoomResult.Offline -> form.copy(error = CreateError.OFFLINE)
                    CreateRoomResult.Failed -> form.copy(error = CreateError.FAILED)
                }
        }
    }

    private fun join(
        code: String,
        scope: CoroutineScope,
    ) {
        sheet = RoomSheet.Join(code, JoinStatus.CHECKING)
        scope.launch {
            val result = runCatching { rooms.join(code) }.getOrDefault(JoinRoomResult.Offline)
            sheet =
                when (result) {
                    is JoinRoomResult.Joined -> {
                        campaignId = result.campaignId
                        RoomSheet.Joined(result.name, result.others, showCharacter = true)
                    }
                    JoinRoomResult.NotFound -> RoomSheet.Join(code, JoinStatus.NOT_FOUND)
                    JoinRoomResult.Full -> RoomSheet.Join(code, JoinStatus.FULL)
                    JoinRoomResult.Offline -> RoomSheet.Join(code, JoinStatus.OFFLINE)
                }
        }
    }

    private fun toggleShowCharacter(
        now: RoomSheet?,
        scope: CoroutineScope,
    ) {
        val show =
            when (now) {
                is RoomSheet.Joined -> (!now.showCharacter).also { sheet = now.copy(showCharacter = it) }
                is RoomSheet.Character -> (!now.showCharacter).also { sheet = now.copy(showCharacter = it) }
                else -> return
            }
        val id = campaignId ?: return
        scope.launch { rooms.setSetting(id, RoomSetting.SHOW_CHARACTER, show) }
    }

    private fun saveCharacter(
        now: RoomSheet?,
        scope: CoroutineScope,
    ) {
        val form = (now as? RoomSheet.Character)?.form?.takeIf { it.canSave } ?: return
        val id = campaignId ?: return
        sheet = null
        scope.launch {
            rooms.addMyCharacter(
                id,
                MyCharacter(
                    form.name,
                    form.characterClass,
                    form.race,
                    form.level,
                    form.hpMax,
                ),
            )
            open(id)
        }
    }

    private fun openAndClose(scope: CoroutineScope) {
        sheet = null
        val id = campaignId ?: return
        scope.launch { open(id) }
    }
}
