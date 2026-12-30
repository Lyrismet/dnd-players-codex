package com.lyrismet.incadent.feature.me.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import com.lyrismet.incadent.core.analytics.LocalAnalyticsTracker
import com.lyrismet.incadent.core.analytics.action
import com.lyrismet.incadent.core.dice.DiceHistory
import com.lyrismet.incadent.core.file.ImportSource
import com.lyrismet.incadent.core.navigation.LocalOverlayNavigator
import com.lyrismet.incadent.core.portrait.ImageCompressor
import com.lyrismet.incadent.core.preferences.AppPreferencesRepository
import com.lyrismet.incadent.core.preferences.HoldHintState
import com.lyrismet.incadent.core.undo.UndoAction
import com.lyrismet.incadent.core.undo.UndoController
import com.lyrismet.incadent.domain.model.Photo
import com.lyrismet.incadent.feature.campaign.domain.model.CampaignStatus
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.campaign.presentation.route.ExportScreen
import com.lyrismet.incadent.feature.codex.domain.model.CharacterSheet
import com.lyrismet.incadent.feature.codex.domain.model.CodexRecords
import com.lyrismet.incadent.feature.codex.domain.model.PartyMember
import com.lyrismet.incadent.feature.codex.domain.model.isSpellTabVisible
import com.lyrismet.incadent.feature.codex.domain.repository.CharacterFeatRepository
import com.lyrismet.incadent.feature.codex.domain.repository.CharacterResourceRepository
import com.lyrismet.incadent.feature.codex.domain.repository.CharacterRestRepository
import com.lyrismet.incadent.feature.codex.domain.repository.CharacterSheetRepository
import com.lyrismet.incadent.feature.codex.domain.repository.CharacterSpellRepository
import com.lyrismet.incadent.feature.codex.domain.repository.CodexRepositories
import com.lyrismet.incadent.feature.codex.presentation.item.ItemsController
import com.lyrismet.incadent.feature.codex.presentation.item.rememberItemsController
import com.lyrismet.incadent.feature.codex.presentation.party.PlayerCharacterPicker
import com.lyrismet.incadent.feature.me.domain.abilityStrips
import com.lyrismet.incadent.feature.me.presentation.spells.SpellImportDeps
import com.lyrismet.incadent.feature.me.presentation.spells.SpellsHandler
import com.lyrismet.incadent.feature.session.domain.model.SessionNote
import com.lyrismet.incadent.feature.session.domain.repository.SessionEntryRepository
import com.lyrismet.incadent.feature.session.domain.repository.SessionNoteRepository
import com.slack.circuit.runtime.presenter.Presenter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first

/** loads the character marked "me" with its sheet and turns every press of the screen into a write */
@Suppress("LongParameterList")
internal class MePresenter(
    private val sheetRepository: CharacterSheetRepository,
    private val resourceRepository: CharacterResourceRepository,
    private val spellRepository: CharacterSpellRepository,
    private val featRepository: CharacterFeatRepository,
    private val imageCompressor: ImageCompressor,
    private val campaignRepository: CampaignRepository,
    private val codexRepositories: CodexRepositories,
    private val restRepository: CharacterRestRepository,
    private val sessionNoteRepository: SessionNoteRepository,
    private val sessionEntryRepository: SessionEntryRepository,
    private val undoController: UndoController,
    private val appPreferencesRepository: AppPreferencesRepository,
    private val spellImport: SpellImportDeps,
    private val picker: PlayerCharacterPicker,
    private val diceHistory: DiceHistory,
    private val importSource: ImportSource,
) : Presenter<MeState> {
    private val partyRepository = codexRepositories.partyRepository

    private suspend fun followsPartyLevel() = appPreferencesRepository.observeFollowPartyLevel().first()

    @Suppress("LongMethod")
    @Composable
    override fun present(): MeState {
        val analytics = LocalAnalyticsTracker.current
        val scope = rememberCoroutineScope()
        val party by remember { partyRepository.observeAll() }.collectAsState(initial = null)
        val campaign by remember { campaignRepository.observeCurrent() }.collectAsState(initial = null)
        val actions =
            remember {
                MeActions(scope, partyRepository, sheetRepository, undoController, ::followsPartyLevel)
            }
        val readOnly = campaign?.status == CampaignStatus.ARCHIVED
        val list = party
        val member = list?.firstOrNull { it.isPlayerCharacter }
        val ui = rememberMeUiState()
        // the records and the notes are only read once a character is picked
        val records =
            if (member != null) {
                rememberMeRecords(codexRepositories, list)
            } else {
                CodexRecords(emptyList(), emptyList(), emptyList(), emptyList())
            }
        val itemsController = rememberItemsController(codexRepositories.itemRepository, undoController)
        val live = if (member != null) rememberLiveSession() else null
        // the open level and the open tile with its throw belong to one character, the next one starts closed
        LaunchedEffect(member?.id) {
            ui.spells.reset()
            ui.popover = null
            ui.initiativeRoll = null
        }
        val holdHint by appPreferencesRepository.observeHoldHintState().collectAsState(initial = HoldHintState.SEEN)
        val undo by undoController.current.collectAsState()
        val characterContent =
            member?.let {
                characterContent(
                    it,
                    ui,
                    readOnly,
                    MeThings(
                        records,
                        itemsController,
                        live?.title,
                        holdHint == HoldHintState.PENDING,
                        undo,
                    ),
                )
            }
        val content =
            when {
                list == null -> MeContent.Loading
                member == null -> MeContent.Pick(pickOptions(list), readOnly, ui.createName)
                else -> characterContent ?: MeContent.Loading
            }
        val eventScope =
            MeEventScope(
                member,
                list.orEmpty(),
                (content as? MeContent.Character)?.character,
                readOnly,
                records,
                live?.id,
            )
        val latestScope by rememberUpdatedState(eventScope)
        val overlay = LocalOverlayNavigator.current
        val campaignId by rememberUpdatedState(campaign?.id)
        val handler =
            rememberHandler(ui, actions, itemsController, { latestScope }, scope) { memberId ->
                campaignId?.let { overlay.goTo(ExportScreen(it, memberId)) }
            }
        // a character just made opens straight on its sheet to be filled in
        val pendingFill by picker.pendingFill.collectAsState()
        val shown = (content as? MeContent.Character)?.let { member?.id }
        LaunchedEffect(shown, pendingFill) {
            if (shown != null && shown == pendingFill) {
                picker.fillOpened()
                handler.handle(MeEvent.Sheet(SheetEvent.FillRequested))
            }
        }
        val eventSink =
            remember(handler, analytics) {
                { event: MeEvent ->
                    analytics.action("Me", event)
                    handler.handle(event)
                }
            }
        return MeState(content = content, eventSink = eventSink)
    }

    @Composable
    private fun rememberHandler(
        ui: MeUiState,
        actions: MeActions,
        itemsController: ItemsController,
        latestScope: () -> MeEventScope,
        scope: CoroutineScope,
        saveToFile: (Long) -> Unit,
    ): MeEventHandler {
        val counters = remember { MeCounterActions(scope, resourceRepository, sheetRepository, undoController) }
        val things =
            remember {
                MeThingsHandler(
                    ui,
                    actions,
                    MeRestActions(scope, restRepository, sessionEntryRepository, undoController),
                    MeItemActions(scope, codexRepositories.itemRepository, undoController),
                    itemsController,
                    scope,
                )
            }
        val spells =
            remember {
                SpellsHandler(
                    ui.spells,
                    scope,
                    resourceRepository,
                    spellRepository,
                    undoController,
                    spellImport,
                    onHoldTipSeen = { appPreferencesRepository.setHoldHintState(HoldHintState.SEEN) },
                )
            }
        val feats = remember { MeFeatsHandler(ui, featRepository, undoController, scope) }
        val portrait = remember { MePortraitHandler(ui, partyRepository, imageCompressor, scope) }
        return remember {
            MeEventHandler(
                latestScope,
                ui,
                actions,
                counters,
                picker,
                things,
                spells,
                feats,
                portrait,
                diceHistory,
                scope,
                importSource,
                saveToFile,
            )
        }
    }

    @Composable
    private fun rememberLiveSession(): SessionNote? {
        val sessionNotes by remember { sessionNoteRepository.observeAll() }.collectAsState(initial = emptyList())
        return sessionNotes.firstOrNull { it.isLive }
    }

    @Composable
    private fun characterContent(
        member: PartyMember,
        ui: MeUiState,
        readOnly: Boolean,
        things: MeThings,
    ): MeContent.Character? {
        val sheet by remember(
            member.id,
        ) { sheetRepository.observeSheet(member.id) }.collectAsState(initial = CharacterSheet())
        val vitals by remember(member.id) { sheetRepository.observeVitals(member.id) }.collectAsState(initial = null)
        val resources by remember(
            member.id,
        ) { resourceRepository.observe(member.id) }.collectAsState(initial = emptyList())
        val spells by remember(member.id) { spellRepository.observe(member.id) }.collectAsState(initial = emptyList())
        val feats by remember(member.id) { featRepository.observe(member.id) }.collectAsState(initial = emptyList())
        // the list only holds the thumbnail, the viewer of the portrait needs the full picture
        val fullPortrait by produceState<Photo?>(null, member.id, member.portrait) {
            value = null
            value = member.portrait?.let { partyRepository.getById(member.id)?.portrait }
        }
        val shownVitals = vitals ?: return null
        val level = member.level ?: 1
        // the skill names are only read while the search is open
        val searchTexts = if (ui.searchOpen) rememberSkillSearchTexts() else emptyMap()
        val query = if (ui.searchOpen) ui.query.trim().lowercase() else ""
        val hasSpells = isSpellTabVisible(sheet)
        val tabs = remember(hasSpells) { meTabs(hasSpells) }
        val figures = remember(sheet, shownVitals.armorClass, level) { MeSheetFigures(sheet, shownVitals, level) }
        val strips =
            remember(sheet, level, query, searchTexts) {
                abilityStrips(
                    sheet,
                    level,
                    if (query.isNotEmpty()) {
                        { skill ->
                            searchTexts[skill].orEmpty().contains(query)
                        }
                    } else {
                        null
                    },
                )
            }
        val items =
            rememberMeItems(member, sheet, ui, things.records, things.controller, codexRepositories, undoController)
        return MeContent.Character(
            buildMeCharacter(
                member.copy(portrait = fullPortrait ?: member.portrait),
                shownVitals,
                sheet,
                figures,
                strips,
                resources,
                spells,
                feats,
                tabs,
                ui,
                readOnly,
                items,
                things.liveSessionTitle,
                things.holdTip,
                things.undo,
            ),
        )
    }

    private fun pickOptions(party: List<PartyMember>?): List<MePickOption> =
        party.orEmpty().filter { !it.fallen }.map { MePickOption(it.id, it.name, it.characterClass, it.level) }
}

/** what the things tab and the rest sheet read besides the sheet itself */
private class MeThings(
    val records: CodexRecords,
    val controller: ItemsController,
    val liveSessionTitle: String?,
    val holdTip: Boolean,
    val undo: UndoAction?,
)
