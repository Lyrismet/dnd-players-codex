package com.lyrismet.incadent.persistence

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.lyrismet.incadent.core.campaign.CurrentCampaign
import com.lyrismet.incadent.db.AppDatabase
import com.lyrismet.incadent.feature.campaign.data.CampaignLookupImpl
import com.lyrismet.incadent.feature.campaign.domain.model.CampaignStatus
import com.lyrismet.incadent.persistence.createAppDatabase
import com.russhwolf.settings.MapSettings

/** a fresh in-memory database built from the real schema and adapters, with one live campaign open */
internal class TestDatabase(
    campaignId: String = FIRST_CAMPAIGN,
) {
    init {
        // a robolectric test has its own class loader, the driver registered by the plain tests is not visible there
        Class.forName("org.sqlite.JDBC")
    }

    val driver: JdbcSqliteDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { AppDatabase.Schema.create(it) }
    val database: AppDatabase = createAppDatabase(driver)

    init {
        addCampaign(campaignId)
    }

    val current = CurrentCampaign(MapSettings(), CampaignLookupImpl(database))

    init {
        current.open(campaignId)
    }

    fun addCampaign(id: String) {
        database.campaignQueries.insert(id, "Campaign $id", CampaignStatus.LIVE, 0L, 0L, "origin-$id")
    }

    companion object {
        const val FIRST_CAMPAIGN = "campaign-1"
        const val SECOND_CAMPAIGN = "campaign-2"
    }
}
