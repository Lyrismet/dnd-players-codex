package com.lyrismet.incadent.feature.session.presentation.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.text.input.TextFieldValue
import com.lyrismet.incadent.core.analytics.LocalAnalyticsTracker
import com.lyrismet.incadent.core.analytics.action
import com.lyrismet.incadent.core.change.rememberFreshChange
import com.lyrismet.incadent.core.errors.ReportFailures
import com.lyrismet.incadent.core.errors.rememberGuardedScope
import com.lyrismet.incadent.core.format.toDisplayDate
import com.lyrismet.incadent.core.format.toDisplayTime
import com.lyrismet.incadent.core.localization.currentAppLanguage
import com.lyrismet.incadent.core.portrait.ImageCompressor
import com.lyrismet.incadent.core.preferences.AppPreferencesRepository
import com.lyrismet.incadent.core.preferences.HoldHintState
import com.lyrismet.incadent.core.preferences.SessionNumbering
import com.lyrismet.incadent.core.toast.autoDismiss
import com.lyrismet.incadent.core.undo.UndoController
import com.lyrismet.incadent.domain.model.EntityKind
import com.lyrismet.incadent.feature.campaign.domain.RoomPeople
import com.lyrismet.incadent.feature.campaign.domain.model.CampaignStatus
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.RoomRepository
import com.lyrismet.incadent.feature.codex.domain.model.CodexRecords
import com.lyrismet.incadent.feature.codex.domain.repository.CodexRepositories
import com.lyrismet.incadent.feature.codex.presentation.form.CodexEntryFormController
import com.lyrismet.incadent.feature.codex.presentation.form.rememberPlaceFailureText
import com.lyrismet.incadent.feature.codex.presentation.quickedit.EntityChange
import com.lyrismet.incadent.feature.codex.presentation.quickedit.QuickEditInteractions
import com.lyrismet.incadent.feature.codex.presentation.quickedit.rememberEntityChangeReporter
import com.lyrismet.incadent.feature.codex.presentation.summary.EntityRef
import com.lyrismet.incadent.feature.codex.presentation.summary.EntitySheetInteractions
import com.lyrismet.incadent.feature.codex.presentation.summary.isEntityLoading
import com.lyrismet.incadent.feature.codex.presentation.summary.rememberFullPhoto
import com.lyrismet.incadent.feature.codex.presentation.summary.selectedEntitySummary
import com.lyrismet.incadent.feature.codex.presentation.summary.withFullPhoto
import com.lyrismet.incadent.feature.combat.domain.repository.CombatFactsSource
import com.lyrismet.incadent.feature.combat.domain.repository.CombatRepository
import com.lyrismet.incadent.feature.combat.presentation.summary.toCardItem
import com.lyrismet.incadent.feature.mention.domain.MentionEntity
import com.lyrismet.incadent.feature.mention.domain.mentionsIn
import com.lyrismet.incadent.feature.mention.domain.pendingQuantityName
import com.lyrismet.incadent.feature.mention.presentation.MentionSessionBodies
import com.lyrismet.incadent.feature.mention.presentation.buildMentionContext
import com.lyrismet.incadent.feature.mention.presentation.toChipItem
import com.lyrismet.incadent.feature.phrases.domain.PhraseOption
import com.lyrismet.incadent.feature.phrases.domain.phraseCompletions
import com.lyrismet.incadent.feature.phrases.domain.phraseLabel
import com.lyrismet.incadent.feature.phrases.domain.phrasePool
import com.lyrismet.incadent.feature.phrases.domain.repository.PhraseSnippetRepository
import com.lyrismet.incadent.feature.phrases.presentation.PhraseSheetController
import com.lyrismet.incadent.feature.phrases.presentation.rememberFrequentPhrases
import com.lyrismet.incadent.feature.phrases.presentation.sheetState
import com.lyrismet.incadent.feature.session.domain.SessionTextNote
import com.lyrismet.incadent.feature.session.domain.SessionTextParts
import com.lyrismet.incadent.feature.session.domain.model.SessionEntry
import com.lyrismet.incadent.feature.session.domain.model.SessionNote
import com.lyrismet.incadent.feature.session.domain.repository.SessionEntryRepository
import com.lyrismet.incadent.feature.session.domain.repository.SessionNoteRepository
import com.lyrismet.incadent.feature.session.domain.sessionActors
import com.lyrismet.incadent.feature.session.domain.sessionNumberLabels
import com.lyrismet.incadent.feature.session.presentation.collectSessionCodexLists
import com.lyrismet.incadent.feature.session.presentation.route.SessionDetailScreen
import com.lyrismet.incadent.feature.session.presentation.route.sessionEntryOpener
import com.lyrismet.incadent.feature.session.presentation.text.SessionTextController
import com.lyrismet.incadent.feature.session.presentation.text.SessionTextSource
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.session_detail_undo_deleted_entry_title
import incadent.shared.generated.resources.session_edit_closed_toast
import incadent.shared.generated.resources.session_edit_reverted_title
import incadent.shared.generated.resources.session_overline_format
import incadent.shared.generated.resources.session_text_actors_items
import incadent.shared.generated.resources.session_text_actors_npc
import incadent.shared.generated.resources.session_text_actors_party
import incadent.shared.generated.resources.session_text_actors_places
import incadent.shared.generated.resources.session_text_actors_quests
import incadent.shared.generated.resources.session_text_actors_species
import incadent.shared.generated.resources.session_text_actors_title
import incadent.shared.generated.resources.session_text_intros_named
import incadent.shared.generated.resources.session_text_intros_plain
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.milliseconds

private val HIGHLIGHT_DURATION = 2800.milliseconds
private const val PHRASE_STRIP_SIZE = 8

@Suppress("LongParameterList")
class SessionDetailPresenter(
    private val screen: SessionDetailScreen,
    private val navigator: Navigator,
    private val sessionNoteRepository: SessionNoteRepository,
    private val sessionEntryRepository: SessionEntryRepository,
    private val combatRepository: CombatRepository,
    private val combatFactsSource: CombatFactsSource,
    private val codexRepositories: CodexRepositories,
    private val undoController: UndoController,
    private val appPreferencesRepository: AppPreferencesRepository,
    private val phraseSnippetRepository: PhraseSnippetRepository,
    private val imageCompressor: ImageCompressor,
    private val campaignRepository: CampaignRepository,
    private val roomRepository: RoomRepository,
) : Presenter<SessionDetailState> {
    private val mentionActions = SessionMentionActions(sessionEntryRepository, undoController)
    private val events =
        SessionDetailEventHandler(
            navigator,
            sessionNoteRepository,
            combatRepository,
            imageCompressor,
            mentionActions,
        )

    // one collection per source the screen reads - a flat merge, not real complexity
    @Suppress("LongMethod")
    @Composable
    override fun present(): SessionDetailState {
        val analytics = LocalAnalyticsTracker.current
        val allSessions by sessionNoteRepository.observeAll().collectAsState(initial = emptyList())
        val allEntries by sessionEntryRepository.observeAll().collectAsState(initial = emptyList())
        val allCombats by combatRepository.observeAll().collectAsState(initial = emptyList())
        val combatToDelete = remember(screen.sessionNoteId) { mutableStateOf<Long?>(null) }
        // null until the first load, so the notes already there are not taken for ones that just arrived
        val loadedEntries by sessionEntryRepository
            .observeForSession(screen.sessionNoteId)
            .collectAsState(initial = null)
        val entries = loadedEntries.orEmpty()
        val codex = collectSessionCodexLists(codexRepositories, combatFactsSource)
        val npcs = codex.npcs
        val locations = codex.locations
        val quests = codex.quests
        val parties = codex.parties
        val species = codex.species
        val items = codex.items
        val facts = codex.facts
        val numbering by appPreferencesRepository
            .observeSessionNumbering()
            .collectAsState(initial = SessionNumbering.ROMAN)
        val pinnedPhrases by phraseSnippetRepository.observeAll().collectAsState(initial = emptyList())
        val frequentPhrases = rememberFrequentPhrases(allEntries)
        val holdHint by appPreferencesRepository.observeHoldHintState().collectAsState(initial = HoldHintState.SEEN)
        val undoAction by undoController.current.collectAsState()
        val failure = remember { mutableStateOf<Throwable?>(null) }
        val scope = rememberGuardedScope { failure.value = it }

        val currentNote = allSessions.find { it.id == screen.sessionNoteId }
        val numberLabel = allSessions.sessionNumberLabels(numbering)[screen.sessionNoteId]

        val highlightedEntryId = remember { mutableStateOf(screen.focusEntryId) }
        val fields =
            rememberFields(
                parties.firstOrNull { it.isPlayerCharacter }?.level,
                parties.any { it.isPlayerCharacter },
                rememberEntityChangeReporter(undoController),
            ) { highlightedEntryId.value = it }
        LaunchedEffect(highlightedEntryId.value) {
            if (highlightedEntryId.value != null) {
                delay(HIGHLIGHT_DURATION)
                highlightedEntryId.value = null
            }
        }
        fields.toast.autoDismiss()
        ReportFailures(failure.value, onReport = { failure.value = null }, known = rememberPlaceFailureText()) {
            fields.toast.value =
                it
        }
        // the bar of a made record points into this screen, so it loses that button once the screen is gone
        DisposableEffect(screen.sessionNoteId) { onDispose { undoController.dropFollowUp() } }
        val titleField = fields.titleField
        val draft = fields.composer.draft
        val editingEntryId = fields.composer.editingEntryId
        val selectedEntryId = fields.composer.selectedEntryId
        val selectedEntityRef = fields.selectedEntityRef

        LaunchedEffect(currentNote?.id) {
            if (titleField.value == null && currentNote != null) {
                titleField.value = currentNote.title
            }
        }

        val sessionBodies =
            remember(currentNote, allSessions, entries, allEntries) {
                mentionSessionBodies(currentNote, allSessions, entries, allEntries)
            }
        val mention =
            buildMentionContext(
                npcs,
                locations,
                quests,
                parties,
                species,
                items,
                draft.value.text,
                draft.value.selection.end,
                sessionBodies,
            )
        // parsing every note is the costly part, so it only reruns when a note or a mention candidate changes
        val campaign by campaignRepository.observeCurrent().collectAsState(initial = null)
        val roomId = campaign?.id?.takeIf { campaign?.room != null }
        val room by remember(roomId) { roomId?.let(roomRepository::observeRoom) ?: flowOf(null) }
            .collectAsState(initial = null)
        val people =
            remember(room, parties) {
                room?.let { RoomPeople(it.members, parties.associate { member -> member.originId to member.name }) }
            }
        val authorship = remember(entries, people) { entryAuthorship(entries, people) }
        val remote =
            rememberFreshChange(loadedEntries, RemoteNotes(), HIGHLIGHT_DURATION) { before, after ->
                remoteNotes(before, after, people?.myUid)
            }
        TrackRemoteEdit(remote, editingEntryId.value, fields.remoteEditor)
        val noteItems =
            remember(entries, mention.candidates, authorship) {
                entries.associate {
                    it.id to it.toItem(mention.candidates, authorship[it.id] ?: EntryAuthorship())
                }
            }
        val cards =
            remember(allCombats) {
                allCombats.filter { it.sessionNoteId == screen.sessionNoteId }.mapNotNull { it.toCardItem() }
            }
        val feed = buildFeed(entries, cards, currentNote?.sessionDate?.date, noteItems)
        val focusIndex =
            highlightedEntryId.value?.let { id ->
                feed.indexOfFirst { it is SessionFeedItem.Note && it.entry.id == id }.takeIf { it >= 0 }
            }
        // like the note items, these only change with a note or a mention candidate, not with the draft
        val entryMentions =
            remember(entries, mention.candidates) { mentionsIn(entries.map { it.body }, mention.candidates) }
        val headerMentions = remember(entryMentions) { entryMentions.map { it.toChipItem() } }

        val selectedSummary =
            selectedEntitySummary(
                selectedEntityRef.value,
                npcs,
                locations,
                quests,
                allSessions,
                allEntries,
                mention.candidates,
                numbering,
                parties,
                species,
                facts,
                items,
            )
        val fullPhoto =
            rememberFullPhoto(selectedSummary, codexRepositories)
        val selectedEntity = fields.speciesNote.withNoteQuantity(selectedSummary?.withFullPhoto(fullPhoto), entries)

        val editingEntryTimeLabel =
            editingEntryId.value?.let { id -> entries.find { it.id == id }?.createdAt?.toDisplayTime() }
        val texts =
            EntryTexts(
                deletedTitle = stringResource(Res.string.session_detail_undo_deleted_entry_title),
                closedToast = stringResource(Res.string.session_edit_closed_toast),
                revertedTitle = stringResource(Res.string.session_edit_reverted_title),
            )
        val titleText = titleField.value ?: currentNote?.title.orEmpty()

        val mentionData = mentionEventData(mention.candidates, mention.entities, allEntries)
        val phrasePool = remember(pinnedPhrases, frequentPhrases) { phrasePool(pinnedPhrases, frequentPhrases) }
        val phraseStrip = remember(phrasePool) { phrasePool.take(PHRASE_STRIP_SIZE).map { it.toItem() } }
        val completions =
            if (mention.suggestions.isEmpty()) phraseCompletions(draft.value.text, phrasePool)?.options else null

        // deliberately renders the same header/feed/composer shape whether or not currentNote
        // has arrived yet from the Flow's cold start - swapping to a distinct "loading" screen
        // for that one frame was the cause of a visible flash on every navigation into this screen
        val readOnly = campaign?.status == CampaignStatus.ARCHIVED
        val language = currentAppLanguage()
        val header =
            SessionHeaderState(
                overline = numberLabel?.let { stringResource(Res.string.session_overline_format, it) }.orEmpty(),
                title = titleText,
                dateLabel = currentNote?.sessionDate?.toDisplayDate(language).orEmpty(),
                isLive = currentNote?.isLive ?: true,
                isTitleEditing = fields.titleEditing.value,
                headerMentions = headerMentions,
            )
        val feedState =
            SessionFeedState(
                items = feed,
                readOnly = readOnly,
                selectedEntryId = selectedEntryId.value,
                editingEntryId = editingEntryId.value,
                highlightedEntryId = highlightedEntryId.value,
                remote = remote,
                inRoom = people != null,
                focusIndex = focusIndex,
            )
        val textSource =
            rememberTextSource(
                header.overline,
                titleText,
                header.dateLabel,
                parties.firstOrNull { it.isPlayerCharacter }?.name,
                entries,
                entryMentions,
            )
        // the sink keeps one identity for the whole screen, so a keystroke does not recompose every note
        val latestEvents =
            rememberUpdatedState { event: SessionDetailEvent ->
                analytics.action("SessionDetail", event)
                val context =
                    EventContext(
                        currentNote,
                        entries,
                        scope,
                        readOnly,
                        combatToDelete,
                        textSource,
                        people,
                        texts,
                    )
                events.handle(event, context, fields, mentionData)
            }
        val eventSink = remember { { event: SessionDetailEvent -> latestEvents.value(event) } }
        return SessionDetailState(
            readOnly = readOnly,
            isLoading = currentNote == null,
            header = header,
            feed = feedState,
            combatDeleteVisible = combatToDelete.value != null,
            draft = draft.value.text,
            draftSelection = draft.value.selection,
            draftComposition = draft.value.composition,
            quantityHint = pendingQuantityName(draft.value.text, draft.value.selection.end),
            mentionSuggestions = mention.suggestions,
            selectedEntity = selectedEntity,
            entityLoading = isEntityLoading(selectedEntityRef.value, selectedEntity),
            quickEdit =
                fields.quickEdit.state(
                    CodexRecords(
                        parties = parties,
                        npcs = npcs,
                        quests = quests,
                        locations = locations,
                        species = species,
                        items = items,
                    ),
                    holdTipAllowed = holdHint == HoldHintState.PENDING,
                    undoAction = undoAction,
                ),
            editingEntryTimeLabel = editingEntryTimeLabel,
            editingEntryId = editingEntryId.value,
            phraseStrip = phraseStrip,
            phraseCompletions = completions.orEmpty().map { it.toItem() },
            phraseSheet = fields.phrases.sheetState(pinnedPhrases, frequentPhrases),
            toast = fields.toast.value,
            deletedMentionSheet = fields.deleted.state(mentionData),
            mentionCreateSheet = fields.create.state(mentionData),
            entryForm = fields.formController.buildState(npcs, locations, species),
            // the sheet speaks of the save only when it was opened from the bar of another player's save
            lastEdit =
                lastEditSheet(
                    entries,
                    fields.lastEditEntryId.value,
                    people,
                    editingEntryId.value.takeIf { fields.remoteEditor.value != null },
                ),
            remoteEdit = remoteEditBar(fields.remoteEditor.value, editingEntryId.value, people),
            textSheet = fields.text.state(textSource),
            eventSink = eventSink,
        )
    }

    // edited locally so live Flow re-emissions from other screens don't clobber in-progress typing
    @Suppress("LongMethod")
    @Composable
    private fun rememberFields(
        playerCharacterLevel: Int?,
        hasPlayerCharacter: Boolean,
        reportChange: suspend (EntityChange) -> Unit,
        onWrite: (Long) -> Unit,
    ): SessionDetailFields {
        val noteId = screen.sessionNoteId
        val selectedEntityRef = remember(noteId) { mutableStateOf<EntityRef?>(null) }
        val recentPlaceIds = remember { mutableStateOf(emptyList<Long>()) }
        val formController =
            CodexEntryFormController.rememberController(
                codexRepositories.npcRepository,
                codexRepositories.partyRepository,
                codexRepositories.questRepository,
                codexRepositories.locationRepository,
                codexRepositories.speciesRepository,
                recentPlaceIds,
                playerCharacterLevel,
                hasPlayerCharacter,
                codexRepositories.npcMerge,
                undoController,
            )
        val draft = remember(noteId) { mutableStateOf(TextFieldValue("")) }
        val entitySheet = entitySheetInteractions(noteId, selectedEntityRef, reportChange)
        return SessionDetailFields(
            titleField = remember(noteId) { mutableStateOf(null) },
            titleEditing = remember(noteId) { mutableStateOf(false) },
            selectedEntityRef = selectedEntityRef,
            entitySheet = entitySheet,
            composer =
                SessionDraftController(
                    noteId,
                    sessionEntryRepository,
                    undoController,
                    draft = draft,
                    editingEntryId = remember(noteId) { mutableStateOf(null) },
                    selectedEntryId = remember(noteId) { mutableStateOf(null) },
                    onWrite = onWrite,
                ),
            deleted =
                DeletedMentionController(
                    remember(noteId) { mutableStateOf(null) },
                    mentionActions,
                    formController,
                ),
            create =
                MentionCreateController(
                    remember(noteId) { mutableStateOf(null) },
                    draft,
                    codexRepositories,
                    undoController,
                    mentionActions,
                    formController,
                ),
            phrases = remember { PhraseSheetController(phraseSnippetRepository) },
            speciesNote = SpeciesNoteController(remember(noteId) { mutableStateOf(null) }, sessionEntryRepository),
            toast = remember(noteId) { mutableStateOf(null) },
            formController = formController,
            quickEdit = quickEditInteractions(noteId, selectedEntityRef, entitySheet, recentPlaceIds),
            text = SessionTextController(remember(noteId) { mutableStateOf(null) }, appPreferencesRepository),
            lastEditEntryId = remember(noteId) { mutableStateOf(null) },
            remoteEditor = remember(noteId) { mutableStateOf(null) },
        )
    }

    // presenter-side controllers share this state with the presenter on purpose, it is not a ui component
    @Suppress("MutableStateParam")
    @Composable
    private fun quickEditInteractions(
        noteId: Long,
        selectedEntityRef: MutableState<EntityRef?>,
        entitySheet: EntitySheetInteractions,
        recentPlaceIds: MutableState<List<Long>>,
    ) = QuickEditInteractions(
        remember(noteId) { mutableStateOf(null) },
        remember(noteId) { mutableStateOf(null) },
        selectedEntityRef,
        entitySheet,
        imageCompressor,
        recentPlaceIds,
        codexRepositories,
        undoController,
    ) {
        appPreferencesRepository.setHoldHintState(HoldHintState.SEEN)
    }

    // presenter-side controllers share this state with the presenter on purpose, it is not a ui component
    @Suppress("MutableStateParam")
    @Composable
    private fun entitySheetInteractions(
        noteId: Long,
        selectedEntityRef: MutableState<EntityRef?>,
        reportChange: suspend (EntityChange) -> Unit,
    ) = EntitySheetInteractions(
        selectedEntityRef,
        codexRepositories,
        navigator.sessionEntryOpener(),
        remember(noteId) { mutableStateOf(emptyList()) },
        onChange = reportChange,
        followsPartyLevel = { appPreferencesRepository.observeFollowPartyLevel().first() },
    )
}

/** the bar of [editor], shown only while a note is still being edited here */
private fun remoteEditBar(
    editor: String?,
    editingId: Long?,
    people: RoomPeople?,
): RemoteEditBar? =
    if (editor == null || editingId == null || people == null) {
        null
    } else {
        RemoteEditBar(people.nameOf(editor), people.colorIndexOf(editor))
    }

/** the account that saved the note being edited here while it was typed, until the edit is saved or dropped */
@Suppress("MutableStateParam") // presenter-side state shared with the fields, it is not a ui component
@Composable
private fun TrackRemoteEdit(
    remote: RemoteNotes,
    editingId: Long?,
    remoteEditor: MutableState<String?>,
) {
    LaunchedEffect(editingId) { remoteEditor.value = null }
    LaunchedEffect(remote) { editingId?.let { remote.edited[it] }?.let { remoteEditor.value = it } }
}

/** the pieces the text of the session is made of, the notes and who they mention are only gathered once it is needed */
@Composable
private fun rememberTextSource(
    overline: String,
    title: String,
    dateLabel: String,
    character: String?,
    entries: List<SessionEntry>,
    mentioned: List<MentionEntity>,
): SessionTextSource {
    val named = stringArrayResource(Res.array.session_text_intros_named)
    val plain = stringArrayResource(Res.array.session_text_intros_plain)
    val actorsTitle = stringResource(Res.string.session_text_actors_title)
    val labels =
        listOf(
            EntityKind.NPC to stringResource(Res.string.session_text_actors_npc),
            EntityKind.LOCATION to stringResource(Res.string.session_text_actors_places),
            EntityKind.QUEST to stringResource(Res.string.session_text_actors_quests),
            EntityKind.SPECIES to stringResource(Res.string.session_text_actors_species),
            EntityKind.PARTY to stringResource(Res.string.session_text_actors_party),
            EntityKind.ITEM to stringResource(Res.string.session_text_actors_items),
        )
    return remember(overline, title, dateLabel, character, entries, mentioned, named, plain, actorsTitle, labels) {
        SessionTextSource(overline, character, named, plain) {
            SessionTextParts(
                heading = listOf(overline, title, dateLabel).filter { it.isNotBlank() }.joinToString(" · "),
                intro = null,
                notes =
                    entries.sortedBy { it.createdAt }.map {
                        SessionTextNote(
                            it.createdAt.toDisplayTime(),
                            it.body,
                        )
                    },
                actorsTitle = actorsTitle,
                actors = sessionActors(mentioned, entries.map { it.body }, labels),
            )
        }
    }
}

private fun PhraseOption.toItem() =
    SessionPhraseItem(
        text = text,
        label = phraseLabel(text),
        isPinned = isPinned,
        entryCount = entryCount,
    )

/** the notes of this session and of the session played just before it - what the empty "@" dropdown draws from */
private fun mentionSessionBodies(
    currentNote: SessionNote?,
    allSessions: List<SessionNote>,
    entries: List<SessionEntry>,
    allEntries: List<SessionEntry>,
): MentionSessionBodies {
    val previousId =
        currentNote?.let { note ->
            allSessions
                .filter { it.id != note.id && it.sessionDate <= note.sessionDate }
                .maxByOrNull { it.sessionDate }
                ?.id
        }
    return MentionSessionBodies(
        current = entries.map { it.body },
        previous = allEntries.filter { it.sessionNoteId == previousId }.map { it.body },
    )
}
