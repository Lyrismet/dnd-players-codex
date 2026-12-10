package com.lyrismet.incadent.feature.campaign.data.file

import com.lyrismet.incadent.core.file.FileOrigin
import com.lyrismet.incadent.core.file.FileSource
import com.lyrismet.incadent.core.file.MemoryFile
import com.lyrismet.incadent.core.portrait.PhotoSlot
import com.lyrismet.incadent.db.AppDatabase
import com.lyrismet.incadent.feature.campaign.domain.model.ConflictMode
import com.lyrismet.incadent.feature.campaign.domain.model.ImportRequest
import com.lyrismet.incadent.feature.campaign.domain.model.ImportTarget
import com.lyrismet.incadent.feature.campaign.domain.model.everything

/**
 * copies a whole campaign the way a file would carry it, then gives every record of the copy a key of its own,
 * so a room made from a campaign never shares a record with it
 */
internal class RoomCampaignCopy(
    private val database: AppDatabase,
    makeThumb: (ByteArray, PhotoSlot) -> ByteArray,
) {
    private val exporter = CampaignExporter(database)
    private val importer = CampaignImporter(database, makeThumb)

    /** the id of the copy of [sourceId] named [name] */
    fun copy(
        sourceId: String,
        name: String,
    ): String {
        val everything = exporter.catalog(sourceId).options.everything()
        val file = MemoryFile().also { exporter.write(sourceId, everything, it) }
        val origin =
            object : FileOrigin {
                override val name = "room"

                override fun open(): FileSource = MemoryFile(file.text.lines())
            }
        val request =
            ImportRequest(ImportTarget.NewCampaign(name), ConflictMode.SKIP, takeAsMine = true, takeVitals = true)
        val copyId = importer.import(origin, request).campaignId
        database.transaction {
            database.campaignQueries.rename(name, copyId)
            rekey(copyId)
        }
        return copyId
    }

    private fun rekey(campaignId: String) {
        with(database.roomCopyQueries) {
            rekeyCampaign(campaignId)
            rekeySpecies(campaignId)
            rekeyPlaces(campaignId)
            rekeyNpcs(campaignId)
            rekeyQuests(campaignId)
            rekeyParty(campaignId)
            rekeySessions(campaignId)
            rekeyEntries(campaignId)
            rekeyCombats(campaignId)
            rekeyCombatants(campaignId)
            rekeyCombatEvents(campaignId)
            rekeyItems(campaignId)
            rekeySheets(campaignId)
            rekeySpells(campaignId)
            rekeyFeats(campaignId)
            rekeyResources(campaignId)
            rekeyDowntimes(campaignId)
        }
    }
}
