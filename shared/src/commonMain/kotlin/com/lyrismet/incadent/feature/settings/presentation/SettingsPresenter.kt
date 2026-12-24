package com.lyrismet.incadent.feature.settings.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import com.lyrismet.incadent.core.analytics.LocalAnalyticsTracker
import com.lyrismet.incadent.core.analytics.action
import com.lyrismet.incadent.core.appinfo.LatestVersionSource
import com.lyrismet.incadent.core.appinfo.UpdatePolicy
import com.lyrismet.incadent.core.appinfo.UpdateStatus
import com.lyrismet.incadent.core.appinfo.VersionNumber
import com.lyrismet.incadent.core.errors.rememberGuardedScope
import com.lyrismet.incadent.core.file.ImportSource
import com.lyrismet.incadent.core.language.LanguageSheet
import com.lyrismet.incadent.core.language.LanguageSheetController
import com.lyrismet.incadent.core.navigation.LocalOverlayNavigator
import com.lyrismet.incadent.core.preferences.AccentColor
import com.lyrismet.incadent.core.preferences.AppLanguage
import com.lyrismet.incadent.core.preferences.AppPreferencesRepository
import com.lyrismet.incadent.core.preferences.AppearanceRepository
import com.lyrismet.incadent.core.preferences.CloudCopy
import com.lyrismet.incadent.core.preferences.CloudCopyRepository
import com.lyrismet.incadent.core.preferences.DEFAULT_FOLLOW_PARTY_LEVEL
import com.lyrismet.incadent.core.preferences.LanguageRepository
import com.lyrismet.incadent.core.preferences.MagicColor
import com.lyrismet.incadent.core.preferences.MentionStyle
import com.lyrismet.incadent.core.preferences.SessionNumbering
import com.lyrismet.incadent.core.preferences.SwipeHintState
import com.lyrismet.incadent.core.swipehint.SwipeHintReplayController
import com.lyrismet.incadent.core.toast.autoDismiss
import com.lyrismet.incadent.feature.campaign.domain.repository.AuthRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignExchangeRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.EntitlementRepository
import com.lyrismet.incadent.feature.campaign.presentation.account.AccountController
import com.lyrismet.incadent.feature.campaign.presentation.account.exportScreen
import com.lyrismet.incadent.feature.campaign.presentation.account.rememberAccountState
import com.lyrismet.incadent.feature.campaign.presentation.account.rememberSignOutFacts
import com.lyrismet.incadent.feature.campaign.presentation.room.RoomServices
import com.lyrismet.incadent.feature.campaign.presentation.sheet.rememberCampaignSheetHost
import com.lyrismet.incadent.feature.phrases.domain.phrasePool
import com.lyrismet.incadent.feature.phrases.domain.repository.PhraseSnippetRepository
import com.lyrismet.incadent.feature.phrases.presentation.PhraseSheetController
import com.lyrismet.incadent.feature.phrases.presentation.rememberFrequentPhrases
import com.lyrismet.incadent.feature.phrases.presentation.sheetState
import com.lyrismet.incadent.feature.session.domain.repository.SessionEntryRepository
import com.slack.circuit.runtime.presenter.Presenter
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.auth_signed_out
import incadent.shared.generated.resources.error_action_failed
import incadent.shared.generated.resources.settings_data_undo_import_done
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Suppress("LongParameterList")
class SettingsPresenter(
    private val languageRepository: LanguageRepository,
    private val appPreferencesRepository: AppPreferencesRepository,
    private val appearanceRepository: AppearanceRepository,
    private val cloudCopyRepository: CloudCopyRepository,
    private val swipeHintReplayController: SwipeHintReplayController,
    private val phraseSnippetRepository: PhraseSnippetRepository,
    private val sessionEntryRepository: SessionEntryRepository,
    private val campaignRepository: CampaignRepository,
    private val importSource: ImportSource,
    private val roomServices: RoomServices,
    private val exchangeRepository: CampaignExchangeRepository,
    private val versionName: String,
    private val latestVersionSource: LatestVersionSource,
    private val updatePolicy: UpdatePolicy,
    private val authRepository: AuthRepository,
    private val entitlementRepository: EntitlementRepository,
) : Presenter<SettingsState> {
    @Suppress("CyclomaticComplexMethod", "LongMethod")
    @Composable
    override fun present(): SettingsState {
        val analytics = LocalAnalyticsTracker.current
        val language by languageRepository.observeLanguage().collectAsState(initial = AppLanguage.RUSSIAN)
        val numbering by appPreferencesRepository
            .observeSessionNumbering()
            .collectAsState(initial = SessionNumbering.ROMAN)
        val mentionStyle by appPreferencesRepository.observeMentionStyle().collectAsState(initial = MentionStyle.FILLED)
        // remembered, a new flow on every recomposition would resubscribe both while the store notifies them
        val accent by remember { appearanceRepository.observeAccent() }.collectAsState(initial = AccentColor.GOLD)
        var accentSheet by remember { mutableStateOf<AccentColor?>(null) }
        val magic by remember { appearanceRepository.observeMagicColor() }.collectAsState(initial = MagicColor.ARCANA)
        var magicSheet by remember { mutableStateOf<MagicColor?>(null) }
        val followPartyLevel by appPreferencesRepository.observeFollowPartyLevel().collectAsState(
            initial = DEFAULT_FOLLOW_PARTY_LEVEL,
        )
        val cloudCopy by remember { cloudCopyRepository.observe() }.collectAsState(initial = CloudCopy())
        val updateStatus by produceState<UpdateStatus>(UpdateStatus.Unknown) {
            value = updatePolicy.statusOf(VersionNumber.parse(versionName), latestVersionSource.latest())
        }
        val toast = remember { mutableStateOf<String?>(null) }
        toast.autoDismiss()
        val failedText = stringResource(Res.string.error_action_failed)
        val campaignHost =
            rememberCampaignSheetHost(campaignRepository, importSource, roomServices) { text -> toast.value = text }
        val languageSheet = remember { LanguageSheetController(languageRepository) }
        val pinnedPhrases by phraseSnippetRepository.observeAll().collectAsState(initial = emptyList())
        val allEntries by sessionEntryRepository.observeAll().collectAsState(initial = emptyList())
        val frequentPhrases = rememberFrequentPhrases(allEntries)
        val phrases = remember { PhraseSheetController(phraseSnippetRepository) }
        val scope = rememberGuardedScope { toast.value = failedText }
        val currentId = campaignHost.current?.id
        val canUndoImport by remember(currentId) {
            currentId?.let(exchangeRepository::observeCanUndoLastImport) ?: flowOf(false)
        }.collectAsState(initial = false)
        var undoPrompt by remember { mutableStateOf(false) }
        val undoneText = stringResource(Res.string.settings_data_undo_import_done)
        val account = rememberAccountState(authRepository, entitlementRepository)
        val signedOutText by rememberUpdatedState(stringResource(Res.string.auth_signed_out))
        val signOut = rememberSignOutFacts(campaignRepository, roomServices.sync)
        val export by rememberUpdatedState(signOut.export)
        val overlay = LocalOverlayNavigator.current
        val accountController =
            remember {
                AccountController(authRepository, onExport = { export?.let { overlay.goTo(it.exportScreen()) } }) {
                    toast.value = signedOutText
                }
            }

        return SettingsState(
            language = language,
            languageSheetOpen = languageSheet.isOpen.value,
            numbering = numbering,
            mentionStyle = mentionStyle,
            accent = accent,
            accentSheet = accentSheet,
            magic = magic,
            magicSheet = magicSheet,
            followPartyLevel = followPartyLevel,
            campaignName = campaignHost.current?.name.orEmpty(),
            campaignSheet = campaignHost.sheet,
            version = versionName,
            updateStatus = updateStatus,
            toast = toast.value,
            pinnedPhraseCount = pinnedPhrases.size,
            frequentPhraseCount = phrasePool(pinnedPhrases, frequentPhrases).count { !it.isPinned },
            phraseSheet = phrases.sheetState(pinnedPhrases, frequentPhrases),
            canUndoImport = canUndoImport,
            undoImportPrompt = undoPrompt,
            account = account,
            accountSheet = accountController.sheet,
            signOut = signOut,
            cloudCopy = cloudCopy,
        ) { event ->
            analytics.action("Settings", event)
            when (event) {
                SettingsEvent.UndoImportRequested -> undoPrompt = true
                SettingsEvent.UndoImportDismissed -> undoPrompt = false
                SettingsEvent.UndoImportConfirmed -> {
                    undoPrompt = false
                    currentId?.let {
                        scope.launch {
                            exchangeRepository.undoLastImport(it)
                            toast.value = undoneText
                        }
                    }
                }
                is SettingsEvent.LanguageSheet -> languageSheet.onEvent(event.event)
                is SettingsEvent.NumberingSelected -> appPreferencesRepository.setSessionNumbering(event.numbering)
                is SettingsEvent.MentionStyleSelected -> appPreferencesRepository.setMentionStyle(event.style)
                SettingsEvent.AccentOpened -> accentSheet = accent
                is SettingsEvent.AccentPicked -> accentSheet = event.accent
                SettingsEvent.AccentApplied -> {
                    accentSheet?.let(appearanceRepository::setAccent)
                    accentSheet = null
                }
                SettingsEvent.AccentDismissed -> accentSheet = null
                SettingsEvent.MagicOpened -> magicSheet = magic
                is SettingsEvent.MagicPicked -> magicSheet = event.magic
                SettingsEvent.MagicApplied -> {
                    magicSheet?.let(appearanceRepository::setMagicColor)
                    magicSheet = null
                }
                SettingsEvent.MagicDismissed -> magicSheet = null
                is SettingsEvent.FollowPartyLevelToggled -> appPreferencesRepository.setFollowPartyLevel(event.follow)
                is SettingsEvent.CloudCopyWithoutPhotosToggled ->
                    cloudCopyRepository.setWithoutPhotos(event.withoutPhotos)
                SettingsEvent.SwipeHintsShowRequested -> {
                    // the row teaches the swipe-to-delete/edit peek, not the unrelated hold-to-edit pin card
                    appPreferencesRepository.setSessionListSwipeHintState(SwipeHintState.PENDING)
                    appPreferencesRepository.setCodexSwipeHintState(SwipeHintState.PENDING)
                    // mirrors the mockup's replayHints - jump to the sessions tab so the hint actually plays
                    swipeHintReplayController.requestSessionsReplay()
                }
                // the store page opens through expect/actual once a real version source exists
                SettingsEvent.UpdateRequested -> Unit
                SettingsEvent.PhrasesOpened -> phrases.open()
                is SettingsEvent.PhraseSheet -> phrases.onEvent(event.event, scope)
                is SettingsEvent.CampaignSheet -> campaignHost.onEvent(event.event)
                is SettingsEvent.Account -> accountController.onEvent(event.event, account, scope)
            }
        }
    }
}
