package com.lyrismet.incadent.feature.campaign.domain.repository

/** the campaign the app comes with, it shows a new player what a diary looks like after a few games */
interface ExampleCampaignRepository {
    /** true until the example was opened or declined for the first time */
    fun isOffered(): Boolean

    /** the player went past the example, the first launch does not offer it again */
    fun decline()

    /** opens the example as a live campaign, out of the archive or put in when it is not there */
    suspend fun open()
}
