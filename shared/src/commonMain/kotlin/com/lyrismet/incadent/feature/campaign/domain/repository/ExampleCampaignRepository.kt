package com.lyrismet.incadent.feature.campaign.domain.repository

/** the campaign the app comes with, it shows a new player what a diary looks like after a few games */
interface ExampleCampaignRepository {
    /** puts the example in and opens it on a device that has had no campaign yet, true when it did */
    suspend fun installOnFirstLaunch(): Boolean

    /** opens the example as a live campaign, out of the archive or put in anew when it was deleted */
    suspend fun reopen()
}
