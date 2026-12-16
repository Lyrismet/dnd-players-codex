package com.lyrismet.incadent.feature.campaign.presentation.room

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.lyrismet.incadent.core.errors.rememberGuardedScope
import com.lyrismet.incadent.core.file.FileOrigin
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignExchangeRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.RoomRepository
import com.lyrismet.incadent.feature.codex.domain.repository.PartyRepository
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import kotlinx.coroutines.launch

/** brings a returning member's old party record back - with the sheet of a file, without it or a new hero instead */
class RoomReturnPresenter(
    private val screen: RoomReturnScreen,
    private val rooms: RoomRepository,
    private val party: PartyRepository,
    private val exchange: CampaignExchangeRepository,
    private val navigator: Navigator,
) : Presenter<RoomReturnState> {
    @Composable
    override fun present(): RoomReturnState {
        val members by remember { party.observeAll() }.collectAsState(initial = emptyList())
        var step by remember { mutableStateOf<ReturnStep>(ReturnStep.Start) }
        var origin by remember { mutableStateOf<FileOrigin?>(null) }
        var busy by remember { mutableStateOf(false) }
        var failed by remember { mutableStateOf(false) }
        val scope =
            rememberGuardedScope {
                busy = false
                failed = true
            }
        // the record comes with the first sync of the room, a moment after the sheet opens
        val record = members.firstOrNull { it.originId == screen.characterKey }
        val card =
            RoomMemberRow(
                uid = "",
                name = screen.playerName,
                color = 0,
                character = record?.let { characterLine(it) },
                left = true,
            )

        fun finish(work: suspend () -> Unit) {
            if (busy) return
            busy = true
            scope.launch {
                work()
                navigator.pop()
            }
        }
        return RoomReturnState(screen.campaignName, card, step, record == null, busy, failed) { event ->
            when (event) {
                is RoomReturnEvent.FilePicked -> {
                    origin = event.origin
                    failed = false
                    step = ReturnStep.Picked(event.origin.name)
                    scope.launch {
                        val hero = exchange.readCharacter(event.origin)
                        if (hero == null) failed = true
                        step = ReturnStep.Picked(event.origin.name, hero)
                    }
                }
                RoomReturnEvent.NoFileClicked -> step = ReturnStep.NoFile
                RoomReturnEvent.NewClicked -> step = ReturnStep.NewCharacter(CharacterForm())
                is RoomReturnEvent.FormChanged -> step = ReturnStep.NewCharacter(event.form)
                RoomReturnEvent.AttachClicked, RoomReturnEvent.BareClicked, RoomReturnEvent.NewSaved ->
                    work(event, step, record?.id, origin)?.let { finish(it) }
                RoomReturnEvent.Closed -> if (!busy) navigator.pop()
            }
        }
    }

    // what a final answer writes, null while it cannot be given yet
    private fun work(
        event: RoomReturnEvent,
        step: ReturnStep,
        memberId: Long?,
        origin: FileOrigin?,
    ): (suspend () -> Unit)? {
        val id = screen.campaignId
        // a new hero needs no old card, the other two answers wait for it to come in
        return when {
            event == RoomReturnEvent.NewSaved ->
                (step as? ReturnStep.NewCharacter)?.form?.takeIf { it.canSave }?.let { form ->
                    { rooms.addMyCharacter(id, form.toCharacter()) }
                }
            memberId == null -> null
            event == RoomReturnEvent.AttachClicked ->
                origin?.takeIf { (step as? ReturnStep.Picked)?.hero != null }?.let { file ->
                    {
                        exchange.attachCharacter(file, id, memberId)
                        rooms.reclaimCharacter(id, memberId)
                    }
                }
            event == RoomReturnEvent.BareClicked -> ({ rooms.reclaimCharacter(id, memberId) })
            else -> null
        }
    }
}
