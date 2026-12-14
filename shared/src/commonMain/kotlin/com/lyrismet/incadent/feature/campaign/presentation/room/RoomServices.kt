package com.lyrismet.incadent.feature.campaign.presentation.room

import com.lyrismet.incadent.feature.campaign.domain.repository.AuthRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.EntitlementRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.RoomRepository
import com.lyrismet.incadent.feature.campaign.domain.repository.SyncRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

/** what the campaign sheets need for rooms, one parameter for every screen that shows them */
@Inject
@SingleIn(AppScope::class)
class RoomServices(
    val auth: AuthRepository,
    val entitlements: EntitlementRepository,
    val rooms: RoomRepository,
    val sync: SyncRepository,
) {
    /** the member counts read last, so a screen opened later draws its mark at once */
    var lastMemberCounts: Map<String, Int>? = null
}
