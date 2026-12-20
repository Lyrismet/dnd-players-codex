package com.lyrismet.incadent.feature.campaign.presentation.room

import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignExchangeRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.CampaignRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.RoomRepository
import com.lyrismet.incadent.feature.codex.domain.repository.PartyRepository
import com.slack.circuit.runtime.CircuitContext
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.runtime.screen.Screen
import com.slack.circuit.runtime.ui.Ui
import com.slack.circuit.runtime.ui.ui
import com.slack.circuit.serialization.CircuitSerializerRegistration
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides

@Inject
@ContributesIntoSet(AppScope::class)
class RoomPresenterFactory(
    private val rooms: RoomRepository,
    private val campaigns: CampaignRepository,
    private val partyRepository: PartyRepository,
    private val services: RoomServices,
    private val exchange: CampaignExchangeRepository,
) : Presenter.Factory {
    override fun create(
        screen: Screen,
        navigator: Navigator,
        context: CircuitContext,
    ): Presenter<*>? =
        when (screen) {
            is RoomScreen -> RoomPresenter(screen, rooms, campaigns, partyRepository, services.sync, navigator)
            RoomLostScreen -> RoomLostPresenter(campaigns, rooms, services.sync, partyRepository)
            RoomMarkScreen -> RoomMarkPresenter(campaigns, services)
            RoomCopyScreen -> RoomCopyPresenter(campaigns)
            is RoomReturnScreen -> RoomReturnPresenter(screen, rooms, partyRepository, exchange, navigator)
            else -> null
        }
}

@Inject
@ContributesIntoSet(AppScope::class)
class RoomUiFactory : Ui.Factory {
    override fun create(
        screen: Screen,
        context: CircuitContext,
    ): Ui<*>? =
        when (screen) {
            is RoomScreen -> ui<RoomState> { state, modifier -> RoomUi(state, modifier) }
            RoomLostScreen -> ui<RoomLostState> { state, modifier -> RoomLostUi(state, modifier) }
            RoomMarkScreen -> ui<RoomMarkState> { state, modifier -> RoomMarkUi(state, modifier) }
            RoomCopyScreen -> ui<RoomCopyState> { state, modifier -> RoomCopyUi(state, modifier) }
            is RoomReturnScreen -> ui<RoomReturnState> { state, modifier -> RoomReturnUi(state, modifier) }
            else -> null
        }
}

@BindingContainer
@ContributesTo(AppScope::class)
object RoomScreenBindings {
    @Provides
    @IntoSet
    fun provideRoomScreenRegistration(): CircuitSerializerRegistration =
        CircuitSerializerRegistration {
            it.subclass(RoomScreen::class, RoomScreen.serializer())
            it.subclass(RoomLostScreen::class, RoomLostScreen.serializer())
            it.subclass(RoomMarkScreen::class, RoomMarkScreen.serializer())
            it.subclass(RoomCopyScreen::class, RoomCopyScreen.serializer())
            it.subclass(RoomReturnScreen::class, RoomReturnScreen.serializer())
        }
}
