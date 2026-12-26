package com.lyrismet.incadent.feature.combat.presentation.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.lyrismet.incadent.core.analytics.LocalAnalyticsTracker
import com.lyrismet.incadent.core.analytics.action
import com.lyrismet.incadent.core.dice.DiceHistory
import com.lyrismet.incadent.core.dice.presentDiceSheet
import com.lyrismet.incadent.core.errors.rememberGuardedScope
import com.lyrismet.incadent.core.file.ImportSource
import com.lyrismet.incadent.core.format.orDash
import com.lyrismet.incadent.core.format.toDisplayTime
import com.lyrismet.incadent.core.preferences.AppPreferencesRepository
import com.lyrismet.incadent.core.preferences.SessionNumbering
import com.lyrismet.incadent.core.toast.ToastMessage
import com.lyrismet.incadent.core.toast.autoDismiss
import com.lyrismet.incadent.feature.campaign.domain.model.CampaignStatus
import com.lyrismet.incadent.feature.campaign.domain.model.isRoomCopy
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.campaign.presentation.room.RoomServices
import com.lyrismet.incadent.feature.campaign.presentation.sheet.rememberCampaignSheetHost
import com.lyrismet.incadent.feature.codex.domain.model.PartyMember
import com.lyrismet.incadent.feature.codex.domain.model.PartyPresence
import com.lyrismet.incadent.feature.codex.domain.repository.CharacterResourceRepository
import com.lyrismet.incadent.feature.codex.domain.repository.CharacterSheetRepository
import com.lyrismet.incadent.feature.codex.domain.repository.CodexRepositories
import com.lyrismet.incadent.feature.combat.domain.grouping.EnemyChip
import com.lyrismet.incadent.feature.combat.domain.grouping.enemyChips
import com.lyrismet.incadent.feature.combat.domain.model.Combat
import com.lyrismet.incadent.feature.combat.domain.model.CombatMode
import com.lyrismet.incadent.feature.combat.domain.model.CombatPhase
import com.lyrismet.incadent.feature.combat.domain.model.CombatSide
import com.lyrismet.incadent.feature.combat.domain.preparation.CombatPreparation
import com.lyrismet.incadent.feature.combat.domain.preparation.PartySeat
import com.lyrismet.incadent.feature.combat.domain.repository.CombatRepository
import com.lyrismet.incadent.feature.combat.domain.round.freeSlots
import com.lyrismet.incadent.feature.combat.domain.round.ownCharacter
import com.lyrismet.incadent.feature.combat.domain.round.simpleLine
import com.lyrismet.incadent.feature.combat.domain.round.simpleSeat
import com.lyrismet.incadent.feature.combat.presentation.combatSessionTarget
import com.lyrismet.incadent.feature.combat.presentation.prep.CombatPrepScreen
import com.lyrismet.incadent.feature.combat.presentation.results.CombatResultsScreen
import com.lyrismet.incadent.feature.combat.presentation.round.CombatRoundScreen
import com.lyrismet.incadent.feature.combat.presentation.simple.SimpleCombatScreen
import com.lyrismet.incadent.feature.session.domain.model.SessionNote
import com.lyrismet.incadent.feature.session.domain.repository.SessionNoteRepository
import com.lyrismet.incadent.feature.session.domain.sessionNumberLabels
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.combat_list_prep_enemies
import incadent.shared.generated.resources.combat_list_prep_no_enemies
import incadent.shared.generated.resources.combat_list_prep_with_allies
import incadent.shared.generated.resources.combat_list_rounds
import incadent.shared.generated.resources.combat_list_row_meta
import incadent.shared.generated.resources.combat_list_session_group
import incadent.shared.generated.resources.combat_simple_hp_span
import incadent.shared.generated.resources.combat_simple_row_meta
import incadent.shared.generated.resources.error_action_failed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

private const val NON_BREAKING_HYPHEN = '‑'

@Suppress("LongParameterList")
class CombatListPresenter(
    private val navigator: Navigator,
    private val combatRepository: CombatRepository,
    private val codexRepositories: CodexRepositories,
    private val sessionNoteRepository: SessionNoteRepository,
    private val campaignRepository: CampaignRepository,
    private val appPreferencesRepository: AppPreferencesRepository,
    private val importSource: ImportSource,
    private val roomServices: RoomServices,
    private val sheets: CharacterSheetRepository,
    private val resources: CharacterResourceRepository,
    private val diceHistory: DiceHistory,
) : Presenter<CombatListState> {
    private val preparation = CombatPreparation(combatRepository)

    @Suppress("LongMethod", "CyclomaticComplexMethod")
    @Composable
    override fun present(): CombatListState {
        val analytics = LocalAnalyticsTracker.current
        val loadedCombats by combatRepository.observeAll().collectAsState(initial = null)
        val combats = loadedCombats.orEmpty()
        val sessions by sessionNoteRepository.observeAll().collectAsState(initial = emptyList())
        val party by remember { codexRepositories.partyRepository.observeAll() }.collectAsState(initial = emptyList())
        val numbering by appPreferencesRepository
            .observeSessionNumbering()
            .collectAsState(initial = SessionNumbering.ROMAN)
        var resetConfirmVisible by remember { mutableStateOf(false) }
        var modeSheetOpen by remember { mutableStateOf(false) }
        val toast = remember { mutableStateOf<ToastMessage?>(null) }
        toast.autoDismiss()
        val failedText = stringResource(Res.string.error_action_failed)
        val scope = rememberGuardedScope { toast.value = ToastMessage(failedText) }
        val campaignHost =
            rememberCampaignSheetHost(campaignRepository, importSource, roomServices) { toast.value = ToastMessage(it) }
        val campaignArchived = campaignHost.current?.status == CampaignStatus.ARCHIVED
        val dice = presentDiceSheet(diceHistory)

        val groups = journalGroups(combats, sessions, numbering)
        val preparing = combats.firstOrNull { it.phase == CombatPhase.PREPARING }
        val ongoing = combats.firstOrNull { it.phase == CombatPhase.ONGOING }
        // a fight in progress is the tab itself, there is no list to look at while it goes
        LaunchedEffect(ongoing?.id) {
            ongoing?.let {
                navigator.resetRoot(
                    if (it.mode == CombatMode.SIMPLE) SimpleCombatScreen(it.id) else CombatRoundScreen(it.id),
                )
            }
        }
        // an empty preparation, or one with only the party in it, is not worth continuing
        val draft = preparing?.takeIf { it.combatants.any { member -> member.side != CombatSide.PARTY } }
        val footer =
            when {
                campaignArchived -> CombatFooter.Hidden
                draft != null -> CombatFooter.Prepared(prepSummary(draft))
                else -> CombatFooter.Start(combatSessionTarget(sessions, numbering).sentence)
            }

        return CombatListState(
            isLoading = isListLoading(loadedCombats, ongoing),
            campaignName = campaignHost.current?.name.orEmpty(),
            roomMark = campaignHost.roomMark,
            campaignId = campaignHost.current?.id,
            campaignArchived = campaignArchived,
            roomCopy = campaignHost.current?.isRoomCopy == true,
            campaignSheet = campaignHost.sheet,
            groups = groups,
            footer = footer,
            resetConfirmVisible = resetConfirmVisible,
            modeSheet = if (modeSheetOpen) CombatModeSheet(party.ownCharacter() != null) else null,
            toast = toast.value,
            dice = dice.state,
        ) { event ->
            analytics.action("CombatList", event)
            when (event) {
                CombatListEvent.StartClicked -> modeSheetOpen = !campaignArchived
                CombatListEvent.ModeSheetDismissed -> modeSheetOpen = false
                is CombatListEvent.ModeChosen ->
                    if (!campaignArchived) {
                        modeSheetOpen = false
                        when (event.mode) {
                            CombatMode.DETAILED -> openPreparation(preparing, party, scope)
                            // the fight opens itself once it is on, like any fight under way
                            CombatMode.SIMPLE -> party.ownCharacter()?.let { scope.launch { startSimple(it) } }
                        }
                    }
                CombatListEvent.ContinueClicked -> if (!campaignArchived) openPreparation(preparing, party, scope)
                // a simple fight has no results to look at, its row is not pressed
                is CombatListEvent.CombatTapped ->
                    navigator.goTo(CombatResultsScreen(event.id, readOnly = true))
                CombatListEvent.ResetClicked -> resetConfirmVisible = true
                CombatListEvent.ResetConfirmed -> {
                    resetConfirmVisible = false
                    scope.launch {
                        combats.filter { it.phase == CombatPhase.PREPARING }.forEach { combatRepository.delete(it.id) }
                    }
                }
                CombatListEvent.ResetDismissed -> resetConfirmVisible = false
                is CombatListEvent.CampaignSheet -> campaignHost.onEvent(event.event)
                CombatListEvent.DiceOpened -> dice.open()
            }
        }
    }

    private fun openPreparation(
        preparing: Combat?,
        party: List<PartyMember>,
        scope: CoroutineScope,
    ) {
        scope.launch {
            val id = preparing?.id ?: preparation.start(now(), party.toSeats())
            navigator.goTo(CombatPrepScreen(id))
        }
    }

    private suspend fun startSimple(own: PartyMember) {
        val vitals = sheets.observeVitals(own.id).first()
        val slots = freeSlots(resources.observe(own.id).first())
        combatRepository.createSimple(null, now(), simpleSeat(own, vitals), slots)
    }

    @Composable
    private fun journalGroups(
        combats: List<Combat>,
        sessions: List<SessionNote>,
        numbering: SessionNumbering,
    ): List<CombatGroupItem> {
        val labels = sessions.sessionNumberLabels(numbering)
        val finished =
            combats.filter {
                it.phase == CombatPhase.FINISHED && (it.outcome != null || it.mode == CombatMode.SIMPLE)
            }
        return sessions
            .sortedByDescending { it.sessionDate }
            .mapNotNull { session ->
                val rows = finished.filter { it.sessionNoteId == session.id }.map { it.toRow() }
                if (rows.isEmpty()) return@mapNotNull null
                val label =
                    stringResource(
                        Res.string.combat_list_session_group,
                        labels.getValue(session.id),
                        session.title,
                    ).uppercase()
                CombatGroupItem(label, rows)
            }
    }

    @Composable
    private fun Combat.toRow(): CombatRowItem {
        val rounds = pluralStringResource(Res.plurals.combat_list_rounds, round, round)
        val time = startedAt.toDisplayTime()
        if (mode == CombatMode.SIMPLE) {
            val line = simpleLine()
            val hp = stringResource(Res.string.combat_simple_hp_span, line.hpStart.orDash(), line.hpEnd.orDash())
            return CombatRowItem(
                id = id,
                title = combatants.firstOrNull()?.name.orEmpty(),
                meta = stringResource(Res.string.combat_simple_row_meta, rounds, hp, time),
                outcome = null,
                mode = mode,
            )
        }
        return CombatRowItem(
            id = id,
            title = combatants.enemyChips().joinToString(", ") { it.label() },
            meta = stringResource(Res.string.combat_list_row_meta, rounds, time),
            outcome = outcome,
            mode = mode,
        )
    }

    @Composable
    private fun prepSummary(draft: Combat): String {
        val enemies = draft.combatants.enemyChips()
        val base =
            if (enemies.isEmpty()) {
                stringResource(Res.string.combat_list_prep_no_enemies)
            } else {
                stringResource(Res.string.combat_list_prep_enemies, enemies.joinToString(", ") { it.summary() })
            }
        val allies = draft.combatants.count { it.side == CombatSide.ALLY }
        return if (allies == 0) base else stringResource(Res.string.combat_list_prep_with_allies, base, allies)
    }
}

// a numbered group reads with the hollow dot and a lone one with the filled dot, the name never breaks at a hyphen
private fun EnemyChip.label(): String =
    (if (several) "○ " else "● ") + name.replace('-', NON_BREAKING_HYPHEN) + if (count > 1) " ×$count" else ""

private fun now(): LocalDateTime = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())

private fun List<PartyMember>.toSeats(): List<PartySeat> =
    filter { it.presence == PartyPresence.IN && !it.fallen }.map { PartySeat(it.id, it.name) }

private fun EnemyChip.summary(): String = name + if (count > 1) " ×$count" else ""

/** nothing to show yet, or a fight is on and the tab is about to open it */
private fun isListLoading(
    loaded: List<Combat>?,
    ongoing: Combat?,
): Boolean = loaded == null || ongoing != null
