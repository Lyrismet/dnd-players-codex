package com.lyrismet.incadent.feature.codex.presentation.form

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.lyrismet.incadent.core.analytics.AnalyticsEvent
import com.lyrismet.incadent.core.analytics.AnalyticsTracker
import com.lyrismet.incadent.core.analytics.LocalAnalyticsTracker
import com.lyrismet.incadent.core.designsystem.component.FormChipOption
import com.lyrismet.incadent.core.format.capitalizeFirst
import com.lyrismet.incadent.core.localization.currentAppLanguage
import com.lyrismet.incadent.core.portrait.CropRect
import com.lyrismet.incadent.core.portrait.ImageCompressor
import com.lyrismet.incadent.core.portrait.PhotoSlot
import com.lyrismet.incadent.core.portrait.encodeAsync
import com.lyrismet.incadent.core.portrait.prepareCropDraftAsync
import com.lyrismet.incadent.core.portrait.recropDraft
import com.lyrismet.incadent.core.preferences.AppLanguage
import com.lyrismet.incadent.core.undo.UndoController
import com.lyrismet.incadent.domain.model.EntityKind
import com.lyrismet.incadent.feature.codex.domain.grouping.PlaceTree
import com.lyrismet.incadent.feature.codex.domain.grouping.classLine
import com.lyrismet.incadent.feature.codex.domain.grouping.duplicateNpcOf
import com.lyrismet.incadent.feature.codex.domain.grouping.srdSuggestions
import com.lyrismet.incadent.feature.codex.domain.grouping.with
import com.lyrismet.incadent.feature.codex.domain.grouping.withRecentPlaces
import com.lyrismet.incadent.feature.codex.domain.model.CreatureType
import com.lyrismet.incadent.feature.codex.domain.model.DamageState
import com.lyrismet.incadent.feature.codex.domain.model.DamageType
import com.lyrismet.incadent.feature.codex.domain.model.Location
import com.lyrismet.incadent.feature.codex.domain.model.Npc
import com.lyrismet.incadent.feature.codex.domain.model.NpcLifeState
import com.lyrismet.incadent.feature.codex.domain.model.NpcStatus
import com.lyrismet.incadent.feature.codex.domain.model.PartyPresence
import com.lyrismet.incadent.feature.codex.domain.model.PartyStatRanges
import com.lyrismet.incadent.feature.codex.domain.model.Quest
import com.lyrismet.incadent.feature.codex.domain.model.QuestStatus
import com.lyrismet.incadent.feature.codex.domain.model.SPECIES_HIT_POINTS_RANGE
import com.lyrismet.incadent.feature.codex.domain.model.Species
import com.lyrismet.incadent.feature.codex.domain.model.SpeciesType
import com.lyrismet.incadent.feature.codex.domain.repository.LocationRepository
import com.lyrismet.incadent.feature.codex.domain.repository.NpcMergeRepository
import com.lyrismet.incadent.feature.codex.domain.repository.NpcRepository
import com.lyrismet.incadent.feature.codex.domain.repository.PartyRepository
import com.lyrismet.incadent.feature.codex.domain.repository.QuestRepository
import com.lyrismet.incadent.feature.codex.domain.repository.SpeciesRepository
import com.lyrismet.incadent.feature.codex.domain.repository.quickLocation
import com.lyrismet.incadent.feature.codex.domain.repository.quickNpc
import com.lyrismet.incadent.feature.codex.domain.repository.quickSpecies
import com.lyrismet.incadent.feature.codex.presentation.style.toStatusColor
import com.lyrismet.incadent.feature.codex.presentation.summary.EntityRef
import com.lyrismet.incadent.feature.codex.presentation.summary.npcLifeLabels
import com.lyrismet.incadent.feature.codex.presentation.summary.npcStatusLabels
import com.lyrismet.incadent.feature.codex.presentation.summary.partyPresenceLabels
import com.lyrismet.incadent.feature.codex.presentation.summary.questStatusLabels
import com.lyrismet.incadent.feature.codex.presentation.summary.speciesTypeLabels
import com.lyrismet.incadent.feature.codex.presentation.summary.toMentionRef
import com.lyrismet.incadent.feature.mention.presentation.MentionField
import com.lyrismet.incadent.feature.mention.presentation.MentionSource
import com.lyrismet.incadent.feature.mention.presentation.toMentionChip
import com.slack.circuit.retained.rememberRetained
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.codex_entry_heading_new_location
import incadent.shared.generated.resources.codex_entry_heading_new_npc
import incadent.shared.generated.resources.codex_entry_heading_new_party
import incadent.shared.generated.resources.codex_entry_heading_new_quest
import incadent.shared.generated.resources.codex_entry_heading_new_species
import incadent.shared.generated.resources.codex_entry_overline_create
import incadent.shared.generated.resources.codex_entry_overline_edit
import incadent.shared.generated.resources.codex_entry_owner_me
import incadent.shared.generated.resources.codex_entry_owner_other
import incadent.shared.generated.resources.codex_entry_save_label_create
import incadent.shared.generated.resources.codex_entry_save_label_edit
import incadent.shared.generated.resources.codex_entry_save_label_invalid
import incadent.shared.generated.resources.codex_party_default_class
import incadent.shared.generated.resources.codex_place_top_level_caption
import incadent.shared.generated.resources.items_sheet_title_new
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

// one entry point per form action - splitting them across classes would only forward the same calls
@Suppress("TooManyFunctions", "LongParameterList")
class CodexEntryFormController private constructor(
    private val fields: MutableState<CodexEntryFormFields?>,
    private val baseline: MutableState<CodexEntryFormFields?>,
    private val discardPrompt: MutableState<Boolean>,
    private val pendingSpeciesState: MutableState<Deferred<Long>?>,
    private val npcRepository: NpcRepository,
    private val partyRepository: PartyRepository,
    private val questRepository: QuestRepository,
    private val locationRepository: LocationRepository,
    private val speciesRepository: SpeciesRepository,
    private val recentPlaceIds: MutableState<List<Long>>,
    // the level a new party member starts with and the "same as yours" shortcut offers, null without a level
    private val playerCharacterLevel: Int?,
    // the first character a campaign gets is the player's own, so the form opens on the owner tab for it
    private val hasPlayerCharacter: Boolean,
    private val npcMerge: NpcFormMerge,
    private val analytics: AnalyticsTracker,
) {
    private val creatureTypes = CreatureTypeFormEditor(fields, speciesRepository)

    private val persister =
        CodexEntryPersister(npcRepository, partyRepository, questRepository, locationRepository, speciesRepository)

    // the species a select sheet just created, still being written when the form is saved
    private var pendingSpecies: Deferred<Long>?
        get() = pendingSpeciesState.value
        set(value) {
            pendingSpeciesState.value = value
        }

    companion object {
        // the recent places are shared with the presenter on purpose, this is a controller and not a ui component
        @Suppress("MutableStateParam")
        @Composable
        fun rememberController(
            npcRepository: NpcRepository,
            partyRepository: PartyRepository,
            questRepository: QuestRepository,
            locationRepository: LocationRepository,
            speciesRepository: SpeciesRepository,
            recentPlaceIds: MutableState<List<Long>>,
            playerCharacterLevel: Int?,
            hasPlayerCharacter: Boolean,
            npcMerge: NpcMergeRepository,
            undoController: UndoController,
        ): CodexEntryFormController {
            val fields = rememberRetained { mutableStateOf<CodexEntryFormFields?>(null) }
            val baseline = rememberRetained { mutableStateOf<CodexEntryFormFields?>(null) }
            val discardPrompt = rememberRetained { mutableStateOf(false) }
            val pendingSpecies = rememberRetained { mutableStateOf<Deferred<Long>?>(null) }
            val analytics = LocalAnalyticsTracker.current
            return CodexEntryFormController(
                fields,
                baseline,
                discardPrompt,
                pendingSpecies,
                npcRepository,
                partyRepository,
                questRepository,
                locationRepository,
                speciesRepository,
                recentPlaceIds,
                playerCharacterLevel,
                hasPlayerCharacter,
                NpcFormMerge(npcRepository, npcMerge, undoController, ::npcMergeTexts),
                analytics,
            )
        }
    }

    /**
     * handles one event of the form sheet. [onQuickAdded] gets the name of a record the quick-add created. Returns
     * true when the form is gone afterwards, so a host can drop what it showed for it.
     */
    @Suppress("CyclomaticComplexMethod")
    fun onEvent(
        event: CodexEntryFormEvent,
        scope: CoroutineScope,
        imageCompressor: ImageCompressor,
        onSave: suspend (EntityKind, Long) -> Unit = { _, _ -> },
        onQuickAdded: suspend (String) -> Unit,
    ): Boolean {
        var isClosed = false
        when (event) {
            is CodexEntryFormEvent.EntryTypeChanged -> onTypeChanged(event.type)
            is CodexEntryFormEvent.EntryFieldChanged -> onFieldChanged(event.field, event.text)
            is CodexEntryFormEvent.EntryPhotoPicked -> onPhotoPicked(scope, imageCompressor, event.slot, event.bytes)
            is CodexEntryFormEvent.EntryPhotoRecropRequested -> onPhotoRecropRequested(event.slot)
            is CodexEntryFormEvent.EntryPhotoCropConfirmed -> onPhotoCropConfirmed(scope, imageCompressor, event.crop)
            CodexEntryFormEvent.EntryPhotoCropCancelled -> onPhotoCropCancelled()
            is CodexEntryFormEvent.EntryPhotoRemoved -> onPhotoRemoved(event.slot)
            is CodexEntryFormEvent.EntryNumberChanged -> onNumberChanged(event.field, event.value)
            is CodexEntryFormEvent.EntryCreatureTypeChanged -> creatureTypes.onChange(event.type)
            CodexEntryFormEvent.EntryClassSelectOpened -> setClassSelect(true)
            CodexEntryFormEvent.EntryClassSelectClosed -> setClassSelect(false)
            is CodexEntryFormEvent.EntryClassChosen -> onClassChosen(event.characterClass, event.subclass)
            is CodexEntryFormEvent.EntryClassesChanged -> fields.value = fields.value?.withClassList(event.classes)
            CodexEntryFormEvent.EntryCreatureTypeSelectOpened -> creatureTypes.onSelectToggled(true)
            CodexEntryFormEvent.EntryCreatureTypeSelectClosed -> creatureTypes.onSelectToggled(false)
            is CodexEntryFormEvent.EntryCustomTypeCreated -> creatureTypes.onCreate(scope, event.name)
            is CodexEntryFormEvent.EntryCustomTypeRenamed -> creatureTypes.onRenamed(scope, event.id, event.name)
            is CodexEntryFormEvent.EntryCustomTypeDeleted -> creatureTypes.onDelete(scope, event.id)
            is CodexEntryFormEvent.EntryVulnerabilityChanged -> onVulnerabilityChanged(event.type, event.state)
            is CodexEntryFormEvent.EntrySrdPicked -> onSrdPicked(event.name, event.type)
            is CodexEntryFormEvent.EntryNpcStatusChanged -> onNpcStatusChanged(event.status)
            is CodexEntryFormEvent.EntryNpcLifeChanged -> onNpcLifeChanged(event.lifeState)
            CodexEntryFormEvent.EntryNpcMergeClicked -> onNpcMergeClicked(scope)
            is CodexEntryFormEvent.EntryPartyOwnerChanged -> onPartyOwnerChanged(event.isPlayerCharacter)
            is CodexEntryFormEvent.EntryPartyPresenceChanged -> onPartyPresenceChanged(event.presence)
            is CodexEntryFormEvent.EntryQuestStatusChanged -> onQuestStatusChanged(event.status)
            is CodexEntryFormEvent.EntryChipToggled -> onChipToggled(event.field, event.id)
            CodexEntryFormEvent.EntryFormSaveClicked -> onSaveClicked(scope, onSave)
            CodexEntryFormEvent.EntryFormClosed -> {
                onClosed()
                isClosed = true
            }
            CodexEntryFormEvent.EntryFormCloseRequested -> isClosed = onCloseRequested()
            CodexEntryFormEvent.EntryFormDiscardPromptDismissed -> onDiscardPromptDismissed()
            CodexEntryFormEvent.EntryPartyLevelFromPlayerClicked -> onPartyLevelFromPlayerClicked()
            is CodexEntryFormEvent.EntryPlaceFieldOpened -> onPlaceFieldOpened(event.field)
            is CodexEntryFormEvent.EntryPlacesChosen -> onPlacesChosen(event.ids)
            is CodexEntryFormEvent.EntryPlaceCreated -> onPlaceCreated(scope, event.name, event.checked)
            CodexEntryFormEvent.EntryPlaceSelectClosed -> onPlaceSelectClosed()
            CodexEntryFormEvent.EntrySpeciesSelectOpened -> onSpeciesSelectToggled(true)
            is CodexEntryFormEvent.EntrySpeciesChosen -> onSpeciesChosen(scope, event.ids)
            is CodexEntryFormEvent.EntrySpeciesCreated -> onSpeciesCreated(scope, event.name)
            is CodexEntryFormEvent.EntrySpeciesSrdChosen -> onSpeciesCreated(scope, event.name, event.type)
            CodexEntryFormEvent.EntrySpeciesSelectClosed -> onSpeciesSelectToggled(false)
            is CodexEntryFormEvent.EntryQuickAddOpened -> onQuickAddOpened(event.field)
            is CodexEntryFormEvent.EntryQuickAddDraftChanged -> onQuickAddDraftChanged(event.text)
            CodexEntryFormEvent.EntryQuickAddSaveClicked -> onQuickAddSaveClicked(scope, onQuickAdded)
            CodexEntryFormEvent.EntryQuickAddCancelled -> onQuickAddCancelled()
        }
        return isClosed
    }

    // defaultType mirrors the mockup's openNew() - the active codex tab pre-selects the form's type
    fun onAddEntryClicked(
        defaultType: EntityKind,
        initialName: String = "",
        reviveId: Long = 0,
        npcStatus: NpcStatus = NpcStatus.NEUTRAL,
    ) {
        open(
            withDefaults(
                CodexEntryFormFields(
                    editingRef = null,
                    type = defaultType,
                    name = initialName,
                    reviveId = reviveId,
                    npcStatus = npcStatus,
                ),
            ),
        )
    }

    // a new party member starts at the player character's level, when that is known
    private fun withDefaults(form: CodexEntryFormFields): CodexEntryFormFields =
        if (form.type == EntityKind.PARTY && form.editingRef == null && form.party.level == null) {
            form.copy(party = form.party.copy(level = playerCharacterLevel, isPlayerCharacter = !hasPlayerCharacter))
        } else {
            form
        }

    private fun open(opened: CodexEntryFormFields) {
        fields.value = opened
        baseline.value = opened
        discardPrompt.value = false
    }

    fun onEditEntryRequested(
        ref: EntityRef,
        scope: CoroutineScope,
    ) {
        scope.launch {
            val loaded =
                when (ref) {
                    // the player's own character changes in the "me" sheet
                    is EntityRef.Party ->
                        partyRepository.getById(ref.id)?.takeIf { !it.isPlayerCharacter }?.let { it.toFields(ref) }
                    is EntityRef.Npc -> npcRepository.getById(ref.id)?.let { it.toFields(ref) }
                    is EntityRef.Quest -> questRepository.getById(ref.id)?.let { it.toFields(ref) }
                    is EntityRef.Species -> speciesRepository.getById(ref.id)?.let { it.toFields(ref) }
                    // an item is edited in its own sheet
                    is EntityRef.Item -> null
                    is EntityRef.Location ->
                        locationRepository.getById(ref.id)?.let { place ->
                            val inside = locationRepository.observeAll().first().filter { it.parentId == ref.id }
                            place.toFields(ref).copy(locationChildIds = inside.map { it.id })
                        }
                }
            if (loaded != null) open(loaded)
        }
    }

    fun onTypeChanged(type: EntityKind) {
        val current = fields.value ?: return
        fields.value = withDefaults(current.copy(type = type))
        // a default the form fills in by itself is not something the user changed
        baseline.value = baseline.value?.let { withDefaults(it.copy(type = type)).copy(type = it.type) }
    }

    private fun setClassSelect(isOpen: Boolean) {
        fields.value = fields.value?.copy(classSelectOpen = isOpen)
    }

    private fun onClassChosen(
        characterClass: String,
        subclass: String,
    ) {
        fields.value =
            fields.value?.copy(characterClass = characterClass, subclass = subclass, classSelectOpen = false)
    }

    fun onFieldChanged(
        field: CodexEntryField,
        text: String,
    ) {
        val current = fields.value ?: return
        fields.value =
            when (field) {
                CodexEntryField.NAME -> current.copy(name = text)
                CodexEntryField.DESCRIPTION -> current.copy(description = text)
                CodexEntryField.NICKNAMES -> current.copy(nicknames = text)
                CodexEntryField.REWARD -> current.copy(reward = text)
                CodexEntryField.PARTY_PLAYER -> current.copy(party = current.party.copy(player = text))
            }
    }

    // the number fields send what they hold, null for an emptied field - the lower bound waits for blur and save
    fun onNumberChanged(
        field: CodexEntryNumberField,
        value: Int?,
    ) {
        val current = fields.value ?: return
        val party = current.party
        val clamped = value?.coerceAtMost(field.range().last)
        fields.value =
            when (field) {
                CodexEntryNumberField.PARTY_LEVEL -> current.copy(party = party.copy(level = clamped))
                CodexEntryNumberField.PARTY_HP_MAX -> current.copy(party = party.copy(hpMax = clamped))
                CodexEntryNumberField.SPECIES_HIT_POINTS -> current.copy(speciesHitPoints = clamped)
            }
    }

    fun onPartyLevelFromPlayerClicked() {
        val current = fields.value ?: return
        fields.value = current.copy(party = current.party.copy(level = playerCharacterLevel))
    }

    fun onVulnerabilityChanged(
        type: DamageType,
        state: DamageState?,
    ) {
        val current = fields.value ?: return
        fields.value = current.copy(vulnerabilities = current.vulnerabilities.with(type, state))
    }

    // an SRD name fills the name and the type, the rest of the form is left as typed
    fun onSrdPicked(
        name: String,
        type: CreatureType,
    ) {
        fields.value = fields.value?.copy(name = name, speciesType = SpeciesType.Builtin(type))
    }

    fun onNpcStatusChanged(status: NpcStatus) {
        fields.value = fields.value?.copy(npcStatus = status)
    }

    fun onNpcLifeChanged(lifeState: NpcLifeState) {
        fields.value = fields.value?.copy(npcLife = lifeState)
    }

    // only one party member can be "вы" - the repository clears the flag from the others on save
    fun onPartyOwnerChanged(isPlayerCharacter: Boolean) {
        val current = fields.value ?: return
        fields.value = current.copy(party = current.party.copy(isPlayerCharacter = isPlayerCharacter))
    }

    fun onPartyPresenceChanged(presence: PartyPresence) {
        val current = fields.value ?: return
        fields.value = current.copy(party = current.party.copy(presence = presence))
    }

    fun onQuestStatusChanged(status: QuestStatus) {
        fields.value = fields.value?.copy(questStatus = status)
    }

    fun onChipToggled(
        field: CodexEntryChipField,
        id: Long,
    ) {
        val current = fields.value ?: return
        fields.value =
            when (field) {
                CodexEntryChipField.QUEST_GIVER -> current.copy(questGiverId = current.questGiverId.toggled(id))
            }
    }

    fun onQuickAddOpened(field: CodexEntryChipField) {
        val current = fields.value ?: return
        fields.value = current.copy(quickAddField = field, quickAddDraft = "")
    }

    fun onQuickAddDraftChanged(text: String) {
        val current = fields.value ?: return
        if (current.quickAddField == null) return
        fields.value = current.copy(quickAddDraft = text)
    }

    fun onQuickAddCancelled() {
        val current = fields.value ?: return
        fields.value = current.copy(quickAddField = null, quickAddDraft = "")
    }

    // creates the minimal stub entity directly through the repository and selects it where the quick-add opened
    fun onQuickAddSaveClicked(
        scope: CoroutineScope,
        onCreate: suspend (String) -> Unit,
    ) {
        val current = fields.value ?: return
        val field = current.quickAddField
        val name = current.quickAddDraft.trim().capitalizeFirst()
        if (field == null || name.isBlank()) return
        // cleared synchronously, same as onSaveClicked - otherwise a second tap re-reads this still-open state
        fields.value = current.copy(quickAddField = null, quickAddDraft = "")
        scope.launch {
            when (field) {
                CodexEntryChipField.QUEST_GIVER -> {
                    val id = npcRepository.upsert(quickNpc(name))
                    fields.value = fields.value?.copy(questGiverId = id)
                }
            }
            onCreate(name)
        }
    }

    fun onSpeciesSelectToggled(isOpen: Boolean) {
        fields.value = fields.value?.copy(speciesSelectOpen = isOpen)
    }

    // an empty list clears the link
    fun onSpeciesChosen(
        scope: CoroutineScope,
        ids: List<Long>,
    ) {
        val current = fields.value ?: return
        pendingSpecies = null
        if (current.type == EntityKind.PARTY) {
            onPartyRaceChosen(scope, current, ids.firstOrNull())
        } else {
            fields.value = current.copy(npcSpeciesId = ids.firstOrNull(), speciesSelectOpen = false)
        }
    }

    // a party member keeps the species name as its race, not a link
    private fun onPartyRaceChosen(
        scope: CoroutineScope,
        current: CodexEntryFormFields,
        speciesId: Long?,
    ) {
        fields.value = current.copy(race = "", speciesSelectOpen = false)
        if (speciesId == null) return
        scope.launch {
            speciesRepository.getById(speciesId)?.let { fields.value = fields.value?.copy(race = it.name) }
        }
    }

    fun onSpeciesCreated(
        scope: CoroutineScope,
        name: String,
        type: CreatureType = CreatureType.HUMANOID,
    ) {
        val current = fields.value
        val trimmed = name.trim().capitalizeFirst()
        if (current == null || trimmed.isBlank()) return
        val species = quickSpecies(trimmed).copy(creatureType = type)
        if (current.type == EntityKind.PARTY) {
            fields.value = current.copy(race = trimmed, speciesSelectOpen = false)
            scope.launch { speciesRepository.upsert(species) }
            return
        }
        fields.value = current.copy(speciesSelectOpen = false)
        val created = scope.async { speciesRepository.upsert(species) }
        pendingSpecies = created
        scope.launch {
            val id = created.await()
            if (pendingSpecies === created) {
                pendingSpecies = null
                fields.value = fields.value?.copy(npcSpeciesId = id)
            }
        }
    }

    fun onPlaceFieldOpened(field: CodexEntryPlaceField) {
        fields.value = fields.value?.copy(placeSelectField = field)
    }

    fun onPlaceSelectClosed() {
        fields.value = fields.value?.copy(placeSelectField = null)
    }

    // a single field keeps the first id, the npc keeps them all - an empty list clears the field
    fun onPlacesChosen(ids: List<Long>) {
        val current = fields.value ?: return
        val field = current.placeSelectField ?: return
        fields.value = current.withPlaces(field, ids).copy(placeSelectField = null)
        recentPlaceIds.value = recentPlaceIds.value.withRecentPlaces(ids)
    }

    // the typed name becomes a new top level place that joins whatever was already checked
    fun onPlaceCreated(
        scope: CoroutineScope,
        name: String,
        checked: List<Long>,
    ) {
        val current = fields.value ?: return
        val field = current.placeSelectField
        val trimmed = name.trim().capitalizeFirst()
        if (field == null || trimmed.isBlank()) return
        fields.value = current.copy(placeSelectField = null)
        scope.launch {
            val id = locationRepository.upsert(quickLocation(trimmed))
            val ids = if (field.isMulti) checked + id else listOf(id)
            fields.value = fields.value?.withPlaces(field, ids)
            recentPlaceIds.value = recentPlaceIds.value.withRecentPlaces(listOf(id))
        }
    }

    // shrinking a big pick runs off the main thread - a second pick while one is working simply wins the race
    fun onPhotoPicked(
        scope: CoroutineScope,
        compressor: ImageCompressor,
        slot: PhotoSlot,
        rawBytes: ByteArray,
    ) {
        if (fields.value == null) return
        val session = baseline.value
        scope.launch {
            val draft = prepareCropDraftAsync(rawBytes, slot, compressor)
            // the form this pick came from may be closed or replaced by now
            if (baseline.value !== session) return@launch
            fields.value = fields.value?.copy(photoCrop = draft)
        }
    }

    fun onPhotoRecropRequested(slot: PhotoSlot) {
        val current = fields.value ?: return
        val stored = if (slot == PhotoSlot.COVER) current.cover else current.portrait
        fields.value = current.copy(photoCrop = stored?.let { recropDraft(it, slot) })
    }

    fun onPhotoCropConfirmed(
        scope: CoroutineScope,
        compressor: ImageCompressor,
        crop: CropRect,
    ) {
        val draft = fields.value?.photoCrop ?: return
        fields.value = fields.value?.copy(photoCrop = null)
        // an untouched window over the stored picture keeps it as it is instead of re-encoding it
        if (draft.keepsStored(crop)) return
        val session = baseline.value
        scope.launch {
            val photo = draft.encodeAsync(crop, compressor)
            if (baseline.value !== session) return@launch
            fields.value =
                fields.value?.let {
                    if (draft.slot == PhotoSlot.COVER) it.copy(cover = photo) else it.copy(portrait = photo)
                }
        }
    }

    fun onPhotoCropCancelled() {
        fields.value = fields.value?.copy(photoCrop = null)
    }

    fun onPhotoRemoved(slot: PhotoSlot) {
        fields.value =
            fields.value?.let {
                if (slot == PhotoSlot.COVER) it.copy(cover = null) else it.copy(portrait = null)
            }
    }

    // the npc being edited goes into the one with the typed name, so the form has nothing left to save
    private fun onNpcMergeClicked(scope: CoroutineScope) {
        val current = fields.value ?: return
        val loserId = (current.editingRef as? EntityRef.Npc)?.id ?: return
        scope.launch { if (npcMerge.run(loserId, current.name)) onClosed() }
    }

    fun onClosed() {
        pendingSpecies = null
        fields.value = null
        baseline.value = null
        discardPrompt.value = false
    }

    /** closes right away when nothing changed, otherwise asks first - returns true when the form is gone */
    fun onCloseRequested(): Boolean {
        val current = fields.value
        val canClose = current == null || !current.hasUnsavedChanges(baseline.value)
        if (canClose) onClosed() else discardPrompt.value = true
        return canClose
    }

    fun onDiscardPromptDismissed() {
        discardPrompt.value = false
    }

    /** the kind of record a save click would create, null while editing or with no name yet */
    fun creatingType(): EntityKind? = fields.value?.takeIf { it.editingRef == null && it.name.isNotBlank() }?.type

    fun onSaveClicked(
        scope: CoroutineScope,
        onSave: suspend (EntityKind, Long) -> Unit = { _, _ -> },
    ) {
        discardPrompt.value = false
        val current = fields.value ?: return
        if (current.name.isBlank()) return
        val created = pendingSpecies
        onClosed()
        scope.launch {
            val form = created?.let { current.copy(npcSpeciesId = it.await()) } ?: current
            val id = persister.save(form.withDefaultClass())
            if (form.editingRef == null) analytics.track(AnalyticsEvent.RecordCreated(form.type))
            onSave(form.type, id)
        }
    }

    // a new character with no class is an adventurer
    private suspend fun CodexEntryFormFields.withDefaultClass(): CodexEntryFormFields =
        if (type == EntityKind.PARTY && editingRef == null && characterClass.isBlank()) {
            copy(characterClass = getString(Res.string.codex_party_default_class))
        } else {
            this
        }

    // one assignment per form-state field - a flat mapping, not real complexity
    @Suppress("LongMethod", "CyclomaticComplexMethod")
    @Composable
    fun buildState(
        npcs: List<Npc>,
        locations: List<Location>,
        species: List<Species>,
        mention: MentionSource? = null,
    ): CodexEntryFormState? {
        val current = fields.value ?: return null
        val isEditing = current.editingRef != null
        val npcLabels = npcStatusLabels()
        val lifeLabels = npcLifeLabels()
        val questLabels = questStatusLabels()
        val partyLabels = partyPresenceLabels()
        val party = current.party
        val places = remember(locations) { PlaceTree(locations) }
        val topLevelLabel = stringResource(Res.string.codex_place_top_level_caption)
        val typeLabels = speciesTypeLabels()
        val customTypes by remember(speciesRepository) {
            speciesRepository.observeCustomTypes()
        }.collectAsState(initial = emptyList())
        val isRussian = currentAppLanguage() == AppLanguage.RUSSIAN
        return CodexEntryFormState(
            mention = mention?.let { MentionField(it, current.editingRef?.toMentionRef()) },
            npcTwin = twinOfEdited(current, npcs, species),
            overline =
                stringResource(
                    if (isEditing) Res.string.codex_entry_overline_edit else Res.string.codex_entry_overline_create,
                ),
            heading = if (isEditing) current.originalName else newEntryHeading(current.type),
            isEditing = isEditing,
            type = current.type,
            name = current.name,
            description = current.description,
            portrait = current.portrait,
            cover = current.cover,
            photoCrop = current.photoCrop,
            race = current.race,
            nicknames = current.nicknames,
            reward = current.reward,
            npcStatusOptions =
                NpcStatus.entries.map { status ->
                    FormChipOption(
                        status,
                        npcLabels.getValue(status),
                        status == current.npcStatus,
                        status.toStatusColor(),
                    )
                },
            npcLifeOptions =
                NpcLifeState.entries.map { life ->
                    FormChipOption(life, lifeLabels.getValue(life), life == current.npcLife, life.toStatusColor())
                },
            questStatusOptions =
                QuestStatus.entries.map { status ->
                    FormChipOption(
                        status,
                        questLabels.getValue(status),
                        status == current.questStatus,
                        status.toStatusColor(),
                    )
                },
            npcPlaces = current.npcLocationIds.mapNotNull { id -> places.find(id)?.toMentionChip() },
            locationChildren = current.locationChildIds.mapNotNull { id -> places.find(id)?.toMentionChip() },
            questPlace = places.find(current.questLocationId)?.toSelectedPlace(places, topLevelLabel),
            locationParent = places.find(current.locationParentId)?.toSelectedPlace(places, topLevelLabel),
            hasParentCandidates =
                locations.any { it.id != (current.editingRef as? EntityRef.Location)?.id },
            placeSelect =
                current.placeSelectField?.let { field ->
                    placeSelectState(
                        field = field,
                        title = placeFieldTitle(field),
                        locations = locations,
                        selectedIds = current.placeIds(field),
                        editing = current.placeEditing(),
                        recentIds = recentPlaceIds.value,
                    )
                },
            npcOptions =
                npcs.map { npc ->
                    FormChipOption(npc.id, npc.name, npc.id == current.questGiverId, npc.status.toStatusColor())
                },
            vulnerabilities = current.vulnerabilities,
            npcSpeciesVulnerabilities =
                species.find { it.id == current.npcSpeciesId }?.vulnerabilities.orEmpty(),
            speciesHitPoints = current.speciesHitPoints,
            creatureTypeLabel = typeLabels.of(current.speciesType).takeIf { current.speciesType != SpeciesType.None },
            creatureTypeSelect =
                if (current.creatureTypeSelectOpen) {
                    creatureTypeSelectState(current.speciesType, customTypes, species)
                } else {
                    null
                },
            npcSpecies =
                species.find { it.id == current.npcSpeciesId }?.let {
                    SelectedSpecies(it.name, typeLabels.of(it))
                },
            speciesSelect =
                if (current.speciesSelectOpen) {
                    speciesSelectState(
                        species,
                        current.npcSpeciesId ?: species.find { it.name.equals(current.race, ignoreCase = true) }?.id,
                        isRussian,
                    )
                } else {
                    null
                },
            srdSuggestions =
                if (current.type == EntityKind.SPECIES && !isEditing) {
                    srdSuggestions(current.name, isRussian).map {
                        SrdSuggestion(it.name(isRussian), it.type)
                    }
                } else {
                    emptyList()
                },
            characterClassLine = classLine(current.characterClass, current.subclass),
            classSelect =
                if (current.classSelectOpen) ClassSelectState(current.characterClass, current.subclass) else null,
            partyPlayer = party.player,
            partyIsPlayerCharacter = party.isPlayerCharacter,
            partyOwnerOptions =
                listOf(
                    FormChipOption(true, stringResource(Res.string.codex_entry_owner_me), party.isPlayerCharacter),
                    FormChipOption(false, stringResource(Res.string.codex_entry_owner_other), !party.isPlayerCharacter),
                ),
            partyLevel = party.level,
            partyClasses = current.classEntries(),
            partyHpMax = party.hpMax,
            // offered only for a member that is not the player character, and only when it would change the level
            partyLevelFromPlayer =
                playerCharacterLevel?.takeIf { !party.isPlayerCharacter && it != party.level },
            partyPresenceOptions =
                PartyPresence.entries.map { presence ->
                    FormChipOption(
                        presence,
                        partyLabels.getValue(presence),
                        presence == party.presence,
                        presence.toStatusColor(),
                    )
                },
            // blocked while a quick-add panel is open - otherwise Save can race its still-pending repository write
            canSave = current.name.isNotBlank() && current.quickAddField == null,
            saveLabel = saveLabel(current.name.isNotBlank(), isEditing),
            quickAddField = current.quickAddField,
            quickAddDraft = current.quickAddDraft,
            isDiscardPromptVisible = discardPrompt.value,
            hasUnsavedChanges = current.hasUnsavedChanges(baseline.value),
        )
    }
}

private fun CodexEntryNumberField.range(): IntRange =
    when (this) {
        CodexEntryNumberField.PARTY_LEVEL -> PartyStatRanges.level
        CodexEntryNumberField.PARTY_HP_MAX -> PartyStatRanges.hpMax
        CodexEntryNumberField.SPECIES_HIT_POINTS -> SPECIES_HIT_POINTS_RANGE
    }

@Composable
private fun newEntryHeading(type: EntityKind): String =
    stringResource(
        when (type) {
            EntityKind.PARTY -> Res.string.codex_entry_heading_new_party
            EntityKind.NPC -> Res.string.codex_entry_heading_new_npc
            EntityKind.QUEST -> Res.string.codex_entry_heading_new_quest
            EntityKind.LOCATION -> Res.string.codex_entry_heading_new_location
            EntityKind.SPECIES -> Res.string.codex_entry_heading_new_species
            EntityKind.ITEM -> Res.string.items_sheet_title_new
        },
    )

@Composable
private fun saveLabel(
    isValid: Boolean,
    isEditing: Boolean,
): String =
    stringResource(
        when {
            !isValid -> Res.string.codex_entry_save_label_invalid
            isEditing -> Res.string.codex_entry_save_label_edit
            else -> Res.string.codex_entry_save_label_create
        },
    )

private fun Long?.toggled(id: Long): Long? = if (this == id) null else id

// only an npc that is being edited can be merged away, a new one is not in the codex yet
@Composable
private fun twinOfEdited(
    form: CodexEntryFormFields,
    npcs: List<Npc>,
    species: List<Species>,
): DuplicateNpc? {
    val id = (form.editingRef as? EntityRef.Npc)?.id?.takeIf { form.type == EntityKind.NPC } ?: return null
    return duplicateNpcOf(form.name, npcs, id)?.let { twinOf(it, species) }
}
