package com.lyrismet.incadent.feature.campaign.data.file

import com.lyrismet.incadent.core.file.FileOrigin
import com.lyrismet.incadent.core.identity.newOriginId
import com.lyrismet.incadent.core.portrait.PhotoSlot
import com.lyrismet.incadent.db.AppDatabase
import com.lyrismet.incadent.domain.model.EntityKind
import com.lyrismet.incadent.feature.campaign.domain.model.ExchangeKind
import com.lyrismet.incadent.feature.campaign.domain.model.FileCharacter
import com.lyrismet.incadent.feature.mention.domain.plainMentionText

/** the "я" of a file (or its only party record) with the sheet, counters and things that point at it */
internal class CharacterRecords(
    val hero: FileRecord.Party,
    val sheet: List<FileRecord>,
    val items: List<FileRecord.Item>,
    // the photos of those things by their id in the file
    val itemPhotos: Map<Long, String> = emptyMap(),
) {
    val summary: FileCharacter get() = FileCharacter(hero.name, hero.race, hero.characterClass, hero.level)
}

/** reads the character of a file, null when the file has no single character to take */
internal fun readCharacterRecords(
    origin: FileOrigin,
    withPhotos: Boolean = true,
): CharacterRecords? {
    val source = origin.open()
    try {
        val reader = CampaignFileReader.open(source)
        val records = generateSequence { reader.nextRecord(skipPhotos = !withPhotos) }.toList()
        val party = records.filterIsInstance<FileRecord.Party>()
        val hero = party.firstOrNull { it.isPlayerCharacter } ?: party.singleOrNull() ?: return null
        val sheet =
            records.filter {
                when (it) {
                    is FileRecord.Sheet -> it.partyId == hero.id
                    is FileRecord.Resource -> it.partyId == hero.id
                    is FileRecord.Spell -> it.partyId == hero.id
                    is FileRecord.Feat -> it.partyId == hero.id
                    else -> false
                }
            }
        val items =
            records.filterIsInstance<FileRecord.Item>().filter {
                it.ownerKind == ExchangeKind.PARTY && it.ownerId == hero.id
            }
        val ids = items.map { it.id }.toSet()
        val photos =
            records
                .filterIsInstance<FileRecord.Photo>()
                .filter { it.owner == PhotoOwner.ITEM && it.ownerId in ids }
                .associate { it.ownerId to it.data }
        return CharacterRecords(hero, sheet, items, photos)
    } finally {
        source.close()
    }
}

/** puts the sheet and the things of [records] on the party record [memberId], what it had before goes */
internal fun attachCharacter(
    database: AppDatabase,
    campaignId: String,
    memberId: Long,
    records: CharacterRecords,
    makeThumb: (ByteArray, PhotoSlot) -> ByteArray,
) {
    database.transaction {
        clearSheet(database, memberId)
        val origins = SheetOrigins(database, campaignId)
        records.sheet.forEach { writeSheetRecord(database, campaignId, memberId, it, origins) }
        val items = database.itemQueries
        items.deleteByOwner(EntityKind.PARTY, memberId)
        records.items.forEach {
            items.insert(
                it.name,
                it.quantity.toLong(),
                it.price?.toLong(),
                it.coin,
                EntityKind.PARTY,
                memberId,
                // the ids inside the file's mentions mean nothing in this campaign
                plainMentionText(it.notes),
                null,
                null,
                campaignId,
                newOriginId(),
                it.worn,
                null,
            )
            val photo = records.itemPhotos[it.id]?.let(::decodeJpeg) ?: return@forEach
            items.setPhoto(photo, makeThumb(photo, PhotoSlot.PORTRAIT), null, items.lastInsertRowId().executeAsOne())
        }
    }
}
