package com.lyrismet.incadent.feature.campaign.presentation.route

import com.slack.circuit.runtime.screen.Screen
import kotlinx.serialization.Serializable

/** the export of a campaign, or of one character when [memberId] names its party record */
@Serializable
data class ExportScreen(
    val campaignId: String,
    val memberId: Long? = null,
) : Screen
