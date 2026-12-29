package com.lyrismet.incadent.feature.campaign.presentation.exchange

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.lyrismet.incadent.core.analytics.AnalyticsEvent
import com.lyrismet.incadent.core.analytics.AnalyticsTracker
import com.lyrismet.incadent.core.analytics.action
import com.lyrismet.incadent.core.designsystem.component.StatusKind
import com.lyrismet.incadent.core.errors.rememberGuardedScope
import com.lyrismet.incadent.core.file.FileStorage
import com.lyrismet.incadent.core.file.SaveFolder
import com.lyrismet.incadent.core.toast.TOAST_DURATION_MS
import com.lyrismet.incadent.feature.campaign.domain.exchange.characterSelection
import com.lyrismet.incadent.feature.campaign.domain.exchange.exportFileName
import com.lyrismet.incadent.feature.campaign.domain.model.ExchangeCatalog
import com.lyrismet.incadent.feature.campaign.domain.model.ExportEstimate
import com.lyrismet.incadent.feature.campaign.domain.model.ExportMode
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignExchangeRepository
import com.lyrismet.incadent.feature.campaign.presentation.route.ExportScreen
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.exchange_file_friend
import incadent.shared.generated.resources.exchange_file_self
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

// a run of quick ticks only measures the last pick
private const val ESTIMATE_DEBOUNCE_MILLIS = 200L

class ExportPresenter(
    private val screen: ExportScreen,
    private val repository: CampaignExchangeRepository,
    private val storage: FileStorage,
    private val navigator: Navigator,
    private val analytics: AnalyticsTracker,
) : Presenter<ExportState> {
    // one flat merge of the export's state and its events, splitting it would only move the vars around
    @Suppress("CyclomaticComplexMethod", "LongMethod")
    @Composable
    override fun present(): ExportState {
        val catalog by produceState<ExchangeCatalog?>(null) { value = repository.loadCatalog(screen.campaignId) }
        // a character file has nothing to pick, so nothing is resolved for it
        val pickable = catalog.takeIf { screen.memberId == null }
        var mode by remember { mutableStateOf(ExportMode.FRIEND) }
        var partyNotes by remember { mutableStateOf(false) }
        var liveFightOn by remember { mutableStateOf(true) }
        var whole by remember { mutableStateOf(true) }
        var hand by remember(pickable) { mutableStateOf(pickable?.let { ExchangePick.handPick(it.options, it.graph) }) }
        var photos by remember { mutableStateOf(true) }
        var writing by remember { mutableStateOf(false) }
        var file by remember { mutableStateOf<String?>(null) }
        var status by remember { mutableStateOf<DeliveryStatus?>(null) }
        var savePrompt by remember { mutableStateOf<SavePrompt?>(null) }
        // the folder stays chosen for the next save of this screen
        var saveFolder by remember { mutableStateOf<SaveFolder?>(null) }
        var delivering by remember { mutableStateOf(ExportDelivery.SHARE) }
        // a finished mark fades out on its own, the spinner stays until the work is over
        LaunchedEffect(status) {
            if (status?.kind != StatusKind.Working && status != null) {
                delay(TOAST_DURATION_MS)
                status = null
            }
        }
        val scope =
            rememberGuardedScope {
                writing = false
                status = DeliveryStatus(delivering, StatusKind.Failure)
            }

        val loaded = catalog
        val character =
            screen.memberId?.let { id ->
                loaded
                    ?.options
                    ?.party
                    ?.firstOrNull { it.id == id }
                    ?.name
                    .orEmpty()
            }
        val heroOnly =
            remember(loaded) { screen.memberId?.let { id -> loaded?.let { characterSelection(id, it.graph) } } }
        val everything = remember(pickable) { pickable?.let { ExchangePick.everything(it.options, it.graph) } }
        val active = (if (whole || mode == ExportMode.SELF) everything else hand)?.withMode(mode)
        // the text of the file does not depend on the photos switch, so a flip of it does not measure again
        val measured =
            if (character != null) {
                heroOnly.takeIf { character.isNotEmpty() }
            } else {
                active?.selection?.copy(mode = mode, partyNotes = partyNotes, liveFight = liveFightOn)
            }
        val estimate by produceState<ExportEstimate?>(null, measured) {
            // the first measure comes at once, only a run of later picks waits
            if (value != null) delay(ESTIMATE_DEBOUNCE_MILLIS)
            value = measured?.let { repository.estimate(screen.campaignId, it) }
        }
        val view = remember(hand, mode) { hand?.withMode(mode)?.toView() }
        val modeLabel =
            stringResource(
                if (mode ==
                    ExportMode.SELF
                ) {
                    Res.string.exchange_file_self
                } else {
                    Res.string.exchange_file_friend
                },
            )

        // a character file is named after the character alone
        val fileName =
            loaded
                ?.let {
                    if (character != null) exportFileName(character) else exportFileName(it.campaignName, modeLabel)
                }.orEmpty()
        return ExportState(
            mode = mode,
            fileName = fileName,
            partyNotes = partyNotes,
            loaded = loaded != null,
            writing = writing,
            campaignName = loaded?.campaignName.orEmpty(),
            character = character,
            whole = whole,
            pick = if (whole || mode == ExportMode.SELF) null else view,
            recordCount = active?.recordCount ?: 0,
            sessionCount = active?.sessionCount ?: 0,
            photos = photos,
            estimate = estimate,
            liveFight = loaded?.liveFight?.takeIf { character == null },
            liveFightOn = liveFightOn,
            canExport =
                if (character != null) {
                    measured != null
                } else {
                    loaded != null && (whole || mode == ExportMode.SELF || active?.isEmpty == false)
                },
            file = file,
            savePrompt = savePrompt?.copy(folder = saveFolder),
            status = status,
        ) { event ->
            analytics.action("Export", event)
            when (event) {
                is ExportEvent.ModeSelected -> mode = event.mode
                ExportEvent.PartyNotesToggled -> partyNotes = !partyNotes
                ExportEvent.LiveFightToggled -> liveFightOn = !liveFightOn
                is ExportEvent.WholeSelected -> whole = event.whole
                is ExportEvent.Pick -> hand = hand?.reduce(event.event)
                ExportEvent.PhotosToggled -> photos = !photos
                is ExportEvent.DeliverClicked ->
                    if (measured != null && !writing) {
                        writing = true
                        delivering = event.delivery
                        status = DeliveryStatus(event.delivery, StatusKind.Working)
                        scope.launch {
                            repository.export(
                                screen.campaignId,
                                measured.copy(photos = photos),
                                storage.createSink(fileName),
                            )
                            if (character == null) analytics.track(AnalyticsEvent.CampaignExported)
                            when (event.delivery) {
                                ExportDelivery.SHARE -> file = fileName
                                ExportDelivery.SAVE -> {
                                    savePrompt = SavePrompt(fileName, fileName, saveFolder, storage.sizeOf(fileName))
                                    status = null
                                }
                            }
                            writing = false
                        }
                    }
                is ExportEvent.SaveNameChanged -> savePrompt = savePrompt?.copy(name = event.name)
                is ExportEvent.SaveFolderPicked -> saveFolder = event.folder
                ExportEvent.SaveCancelled -> savePrompt = null
                is ExportEvent.Delivered -> {
                    file = null
                    savePrompt = null
                    // a share or a cancelled dialog has no outcome to show
                    status =
                        event.saved?.let {
                            DeliveryStatus(ExportDelivery.SAVE, if (it) StatusKind.Success else StatusKind.Failure)
                        }
                }
                ExportEvent.Closed -> navigator.pop()
            }
        }
    }
}
