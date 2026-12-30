package com.lyrismet.incadent.feature.campaign.presentation.exchange

import com.lyrismet.incadent.feature.campaign.domain.model.ConflictMode
import com.lyrismet.incadent.feature.campaign.domain.model.ExchangeKind
import com.lyrismet.incadent.feature.campaign.domain.model.ExchangeRef
import com.lyrismet.incadent.feature.campaign.domain.model.ImportPlan
import com.lyrismet.incadent.feature.campaign.domain.model.ImportRequest
import com.lyrismet.incadent.feature.campaign.domain.model.ImportTarget
import com.lyrismet.incadent.feature.campaign.domain.model.RecordStatus
import com.lyrismet.incadent.feature.campaign.domain.model.Resolution

/** who the character of a file is to the open campaign: nobody yet, a namesake, or the very same character */
enum class CharacterMatch { NEW, NAMESAKE, SAME }

/** what the character import does with the open campaign, [ownCopy] when the player already plays this character */
data class CharacterImport(
    val match: CharacterMatch,
    val replace: Boolean,
    val takeAsMine: Boolean,
    val ownCopy: Boolean,
)

/** the import of the character file behind [plan], [replace] and [takeAsMine] are null until the person chooses */
fun characterImport(
    plan: ImportPlan,
    replace: Boolean?,
    takeAsMine: Boolean?,
): CharacterImport {
    val match =
        when (plan.records.firstOrNull { it.ref.kind == ExchangeKind.PARTY }?.status) {
            RecordStatus.SAME, RecordStatus.CHANGED -> CharacterMatch.SAME
            RecordStatus.SAME_NAME -> CharacterMatch.NAMESAKE
            else -> CharacterMatch.NEW
        }
    val ownCopy = plan.personal?.ownCopy == true
    return CharacterImport(
        match = match,
        // a namesake may be somebody else, so it is only replaced when the person says so
        replace = match == CharacterMatch.SAME || (match == CharacterMatch.NAMESAKE && replace == true),
        // a known character next to the player's own one is a friend's, the mark stays where it is
        takeAsMine =
            ownCopy || (takeAsMine ?: (match != CharacterMatch.SAME || plan.personal?.marked != true)),
        ownCopy = ownCopy,
    )
}

/** the whole file goes in, over the character already there or next to it */
fun CharacterImport.request(
    target: ImportTarget,
    plan: ImportPlan,
): ImportRequest {
    fun refs(status: RecordStatus): Set<ExchangeRef> =
        plan.records
            .filter { it.status == status }
            .map { it.ref }
            .toSet()
    return ImportRequest(
        target = target,
        conflicts = ConflictMode.SKIP,
        replace = if (replace) plan.records.map { it.ref }.toSet() else emptySet(),
        resolutions = refs(RecordStatus.SIMILAR).associateWith { Resolution.APART },
        mergeNameTwins = replace,
        restore = refs(RecordStatus.DELETED_BEFORE),
        takeAsMine = takeAsMine,
        takeVitals = true,
    )
}
