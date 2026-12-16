package com.lyrismet.incadent.feature.campaign.presentation.room

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.lyrismet.incadent.core.errors.rememberGuardedScope
import com.lyrismet.incadent.core.format.joinWithDot
import com.lyrismet.incadent.core.navigation.LocalOverlayNavigator
import com.lyrismet.incadent.feature.campaign.domain.model.ROOM_MAX_MEMBERS
import com.lyrismet.incadent.feature.campaign.domain.model.RoomActionResult
import com.lyrismet.incadent.feature.campaign.domain.model.RoomDetails
import com.lyrismet.incadent.feature.campaign.domain.model.RoomInvite
import com.lyrismet.incadent.feature.campaign.domain.model.RoomParticipant
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.RoomRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.SyncRepository
import com.lyrismet.incadent.feature.campaign.domain.room.roomCodeDaysLeft
import com.lyrismet.incadent.feature.campaign.presentation.exchange.ExportScreen
import com.lyrismet.incadent.feature.campaign.presentation.sheet.classAndLevel
import com.lyrismet.incadent.feature.codex.domain.model.PartyMember
import com.lyrismet.incadent.feature.codex.domain.repository.PartyRepository
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** loads the room of one campaign and carries out what its sheet asks for */
class RoomPresenter(
    private val screen: RoomScreen,
    private val rooms: RoomRepository,
    private val campaigns: CampaignRepository,
    private val partyRepository: PartyRepository,
    private val sync: SyncRepository,
    private val navigator: Navigator,
) : Presenter<RoomState> {
    @Composable
    override fun present(): RoomState {
        val campaignName by remember {
            campaigns.observeAll().map { all -> all.firstOrNull { it.id == screen.campaignId }?.name.orEmpty() }
        }.collectAsState(initial = "")
        val room by remember { rooms.observeRoom(screen.campaignId) }.collectAsState(initial = null)
        val party by remember { partyRepository.observeAll() }.collectAsState(initial = emptyList())
        val synced by remember { sync.observeStatus() }.collectAsState()

        val ui = remember { RoomSheetUiState(if (screen.leaving) RoomDialog.Leave else null) }
        val overlay = LocalOverlayNavigator.current
        val mine = party.firstOrNull { it.isPlayerCharacter }
        val scope = rememberGuardedScope { ui.fail() }
        val view = room?.let { toView(it, party) }

        return RoomState(
            campaignName = campaignName,
            room = view,
            menuFor = ui.menuFor,
            dialog = ui.dialog,
            busy = ui.busy,
            error = ui.error,
            sync = synced?.takeIf { it.campaignId == screen.campaignId }?.status,
            myCharacter = mine?.name,
        ) { event ->
            when (event) {
                RoomSheetEvent.Closed -> if (!ui.busy) navigator.pop()
                is RoomSheetEvent.SettingChanged ->
                    scope.launch { rooms.setSetting(screen.campaignId, event.setting, event.on) }
                RoomSheetEvent.RetryClicked -> sync.retry()
                RoomSheetEvent.NewCodeClicked -> ui.run(scope, { rooms.resetCode(screen.campaignId) })
                RoomSheetEvent.Confirmed -> confirm(ui, campaignName, scope)
                // the room sheet comes back with the dialog open once the export closes
                RoomSheetEvent.LeaveExportClicked ->
                    mine?.let {
                        navigator.pop()
                        overlay.goTo(RoomScreen(screen.campaignId, leaving = true))
                        overlay.goTo(ExportScreen(screen.campaignId, it.id))
                    }
                else -> ui.onEvent(event, view)
            }
        }
    }

    private fun confirm(
        ui: RoomSheetUiState,
        campaignName: String,
        scope: CoroutineScope,
    ) {
        val id = screen.campaignId
        when (val open = ui.dialog) {
            is RoomDialog.ResetCode -> ui.run(scope, { rooms.resetCode(id) })
            is RoomDialog.Exclude ->
                ui.run(scope, { rooms.exclude(id, open.member.uid) })
            is RoomDialog.Delete ->
                if (open.matches(campaignName)) {
                    ui.run(scope, { rooms.delete(id) }) { navigator.pop() }
                }
            RoomDialog.Leave ->
                ui.run(scope, { rooms.leave(id) }) {
                    campaigns.deleteWithData(id)
                    navigator.pop()
                }
            null -> Unit
        }
    }

    @Composable
    private fun toView(
        room: RoomDetails,
        party: List<PartyMember>,
    ): RoomView {
        val byKey = party.associateBy { it.originId }
        val rows =
            room.members.mapIndexed { index, member ->
                val record = byKey[member.characterKey]
                RoomMemberRow(
                    uid = member.uid,
                    name = member.name,
                    color = index,
                    character = record?.takeUnless { member.hiddenFromMe }?.let { characterLine(it) },
                    hidden = member.hiddenFromMe,
                    isMe = member.isMe,
                    isOwner = member.isOwner,
                    left = member.left,
                )
            }
        val me = room.members.firstOrNull { it.isMe && !it.left }
        return RoomView(
            isOwner = room.isOwner,
            memberCount = room.memberCount,
            invite = if (room.isOwner) inviteOf(room.invite, room.memberCount) else null,
            members = rows,
            settings = me?.let { settingsOf(it, byKey[it.characterKey]) },
        )
    }

    @OptIn(ExperimentalTime::class)
    private fun inviteOf(
        invite: RoomInvite,
        memberCount: Int,
    ): InviteView {
        val now = Clock.System.now().toEpochMilliseconds()
        return when {
            memberCount >= ROOM_MAX_MEMBERS -> InviteView.Full
            invite.expiresAt <= now -> InviteView.Expired(invite.code)
            else -> InviteView.Code(invite.code, roomCodeDaysLeft(invite.expiresAt, now))
        }
    }

    private fun settingsOf(
        me: RoomParticipant,
        record: PartyMember?,
    ) = MyRoomSettings(me.showCharacter, me.allowEdits, me.signByCharacter, me.name, record?.name)
}

// "Мира · тифлинг, колдунья 7 ур."
@Composable
internal fun characterLine(
    name: String,
    race: String,
    characterClass: String,
    level: Int?,
): String {
    val details =
        listOf(race.lowercase(), classAndLevel(characterClass, level))
            .filter {
                it.isNotBlank()
            }.joinToString(", ")
    return joinWithDot(name, details)
}

@Composable
internal fun characterLine(member: PartyMember): String =
    characterLine(member.name, member.race, member.characterClass, member.level)

/** what the open sheet keeps to itself - the menu, the confirmation and the change on its way */
private class RoomSheetUiState(
    opened: RoomDialog?,
) {
    var menuFor by mutableStateOf<String?>(null)
        private set
    var dialog by mutableStateOf(opened)
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<RoomActionResult?>(null)
        private set

    fun onEvent(
        event: RoomSheetEvent,
        view: RoomView?,
    ) {
        when (event) {
            is RoomSheetEvent.MenuOpened -> menuFor = event.uid
            RoomSheetEvent.MenuClosed -> menuFor = null
            is RoomSheetEvent.ExcludeClicked -> {
                menuFor = null
                dialog = view?.members?.firstOrNull { it.uid == event.uid }?.let(RoomDialog::Exclude)
            }
            RoomSheetEvent.ResetClicked ->
                dialog = (view?.invite as? InviteView.Code)?.let { RoomDialog.ResetCode(it.code) }
            RoomSheetEvent.DeleteClicked -> dialog = RoomDialog.Delete()
            RoomSheetEvent.LeaveClicked -> dialog = RoomDialog.Leave
            is RoomSheetEvent.TypedChanged ->
                if (dialog is RoomDialog.Delete) dialog = RoomDialog.Delete(event.value)
            RoomSheetEvent.DialogDismissed -> dialog = null
            // the presenter carries these out
            RoomSheetEvent.Closed,
            RoomSheetEvent.RetryClicked,
            RoomSheetEvent.Confirmed,
            RoomSheetEvent.LeaveExportClicked,
            RoomSheetEvent.NewCodeClicked,
            is RoomSheetEvent.SettingChanged,
            -> Unit
        }
    }

    // one change at a time, a second tap while the server answers is dropped
    fun run(
        scope: CoroutineScope,
        change: suspend () -> RoomActionResult,
        done: suspend () -> Unit = {},
    ) {
        if (busy) return
        busy = true
        error = null
        dialog = null
        scope.launch {
            val result = change()
            if (result == RoomActionResult.DONE) done() else error = result
            busy = false
        }
    }

    fun fail() {
        busy = false
        error = RoomActionResult.FAILED
    }
}
