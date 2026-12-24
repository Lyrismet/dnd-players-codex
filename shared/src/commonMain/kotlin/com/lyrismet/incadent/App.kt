package com.lyrismet.incadent

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import com.lyrismet.incadent.core.analytics.LocalAnalyticsTracker
import com.lyrismet.incadent.core.designsystem.AppTheme
import com.lyrismet.incadent.core.designsystem.component.LocalReduceMotion
import com.lyrismet.incadent.core.designsystem.component.systemReduceMotion
import com.lyrismet.incadent.core.file.ImportSource
import com.lyrismet.incadent.core.localization.AppEnvironment
import com.lyrismet.incadent.core.localization.customAppLocale
import com.lyrismet.incadent.core.navigation.LocalOverlayNavigator
import com.lyrismet.incadent.core.navigation.LocalTabSwitcher
import com.lyrismet.incadent.core.navigation.OverlayNavigator
import com.lyrismet.incadent.core.navigation.rememberOverlayNavigator
import com.lyrismet.incadent.core.preferences.AccentColor
import com.lyrismet.incadent.core.preferences.AppLanguage
import com.lyrismet.incadent.core.preferences.MagicColor
import com.lyrismet.incadent.core.preferences.MentionStyle
import com.lyrismet.incadent.core.review.ReviewPrompt
import com.lyrismet.incadent.core.review.rememberReviewRequest
import com.lyrismet.incadent.di.AppGraph
import com.lyrismet.incadent.feature.campaign.domain.dropRoomCampaigns
import com.lyrismet.incadent.feature.campaign.presentation.CampaignLibraryScreen
import com.lyrismet.incadent.feature.campaign.presentation.exchange.ImportScreen
import com.lyrismet.incadent.feature.campaign.presentation.room.RoomLostScreen
import com.lyrismet.incadent.feature.campaign.presentation.room.RoomReturnScreen
import com.lyrismet.incadent.feature.campaign.presentation.sheet.LocalRoomPeople
import com.lyrismet.incadent.feature.campaign.presentation.sheet.rememberRoomPeople
import com.lyrismet.incadent.feature.codex.presentation.summary.LocalRecordEdits
import com.lyrismet.incadent.feature.combat.domain.model.CombatPhase
import com.lyrismet.incadent.feature.combat.domain.repository.CombatRepository
import com.lyrismet.incadent.feature.mention.presentation.LocalMentionStyle
import com.slack.circuit.foundation.CircuitCompositionLocals
import com.slack.circuit.foundation.CircuitContent
import com.slack.circuit.foundation.NavEvent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import kotlin.time.Duration.Companion.milliseconds

private const val SPLASH_HOLD_MILLIS = 1500
private const val SPLASH_FADE_MILLIS = 450

private enum class SplashPhase { VISIBLE, FADING, GONE }

/** composition root - wires locale, theme and the Circuit instance, then hands off to the navigation shell */
@Suppress("LongMethod") // the root reads every app-wide source once
@Composable
fun App(
    graph: AppGraph,
    modifier: Modifier = Modifier,
    onExit: () -> Unit = {},
) {
    val language by graph.languageRepository.observeLanguage().collectAsState(initial = AppLanguage.RUSSIAN)
    LaunchedEffect(language) { customAppLocale = language.tag }
    val mentionStyle by graph.appPreferencesRepository
        .observeMentionStyle()
        .collectAsState(initial = MentionStyle.FILLED)
    val accent by graph.appearanceRepository.observeAccent().collectAsState(initial = AccentColor.GOLD)
    val magic by graph.appearanceRepository.observeMagicColor().collectAsState(initial = MagicColor.ARCANA)
    // the open room keeps in step with its room for as long as the app is on screen
    LaunchedEffect(Unit) { graph.roomRepository.syncOpenRoom() }
    // the own campaigns travel between the devices of the account
    LaunchedEffect(Unit) { graph.syncRepository.syncPersonal() }
    // signed out, here or before this launch, the rooms of the account leave the phone
    LaunchedEffect(Unit) {
        val auth = graph.authRepository
        if (auth.isAvailable) {
            auth.observeAccount().collect {
                if (it ==
                    null
                ) {
                    graph.campaignRepository.dropRoomCampaigns()
                }
            }
        }
    }

    val roomPeople = rememberRoomPeople(graph.campaignRepository, graph.roomRepository)
    val recordEdits by graph.recordEditRepository.observe().collectAsState(initial = emptyMap())

    var splashPhase by remember { mutableStateOf(SplashPhase.VISIBLE) }
    LaunchedEffect(Unit) {
        delay(SPLASH_HOLD_MILLIS.toLong().milliseconds)
        splashPhase = SplashPhase.FADING
        delay(SPLASH_FADE_MILLIS.toLong().milliseconds)
        splashPhase = SplashPhase.GONE
    }

    ReviewEffect(graph.reviewPrompt)

    // null until the first emission - the splash covers it, so the library never flashes before the tabs
    val campaigns by graph.campaignRepository.observeAll().collectAsState(initial = null)
    val currentCampaignId by graph.campaignRepository
        .observeCurrent()
        .map { it?.id }
        .collectAsState(initial = null)

    // circuit and tab state sit above AppEnvironment - its key() recomposes everything below on a language change.
    // A campaign switch rebuilds the tabs, so no screen of the old campaign stays on a back stack.
    CircuitCompositionLocals(graph.circuit) {
        // above the key, a member back in a room gets the return sheet over the campaign it has just opened
        val overlay =
            rememberOverlayNavigator(currentCampaignId) {
                it is RoomReturnScreen && it.campaignId == currentCampaignId
            }
        key(currentCampaignId) {
            val tabs = rememberAppTabsState()

            AppEnvironment {
                CompositionLocalProvider(
                    LocalMentionStyle provides mentionStyle,
                    LocalOverlayNavigator provides overlay,
                    LocalTabSwitcher provides { tab -> tabs.selectedTabIndex.value = tab.ordinal },
                    LocalAnalyticsTracker provides graph.analytics,
                    LocalRoomPeople provides roomPeople,
                    LocalRecordEdits provides recordEdits,
                    LocalReduceMotion provides systemReduceMotion(),
                ) {
                    AppTheme(accent, magic) {
                        Box(modifier = modifier.fillMaxSize()) {
                            when {
                                currentCampaignId != null ->
                                    AppTabHost(
                                        graph.undoController,
                                        graph.swipeHintReplayController,
                                        tabs,
                                        onExit,
                                        rememberCombatRound(graph.combatRepository),
                                    )
                                campaigns != null -> CircuitContent(CampaignLibraryScreen)
                            }
                            AppOverlays(overlay, graph.importSource, currentCampaignId != null)
                            if (splashPhase != SplashPhase.GONE) {
                                val splashAlpha by animateFloatAsState(
                                    targetValue = if (splashPhase == SplashPhase.VISIBLE) 1f else 0f,
                                    animationSpec = tween(SPLASH_FADE_MILLIS),
                                )
                                Splash(version = graph.appVersion.name, modifier = Modifier.alpha(splashAlpha))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** the screens opened over the app, the import sheet for a file that arrives from outside and the lost room notice */
@Composable
private fun AppOverlays(
    overlay: OverlayNavigator,
    importSource: ImportSource,
    hasCampaign: Boolean,
) {
    if (hasCampaign) CircuitContent(RoomLostScreen)
    val file by importSource.file.collectAsState()
    LaunchedEffect(file) {
        if (file != null && overlay.top != ImportScreen) overlay.goTo(ImportScreen)
    }
    val open = overlay.top ?: return
    key(open) { CircuitContent(open, onNavEvent = { if (it is NavEvent.Pop) overlay.pop() }) }
}

/** opens the rating window of the store once a saved fight asked for it */
@Composable
private fun ReviewEffect(prompt: ReviewPrompt) {
    val requested by prompt.requested.collectAsState()
    val request = rememberReviewRequest()
    LaunchedEffect(requested) {
        if (requested) {
            prompt.onHandled()
            request()
        }
    }
}

/** the round of the fight in progress, shown over the combat tab */
@Composable
private fun rememberCombatRound(repository: CombatRepository): Int? {
    val round by remember(repository) {
        repository.observeAll().map { combats -> combats.firstOrNull { it.phase == CombatPhase.ONGOING }?.round }
    }.collectAsState(initial = null)
    return round
}
