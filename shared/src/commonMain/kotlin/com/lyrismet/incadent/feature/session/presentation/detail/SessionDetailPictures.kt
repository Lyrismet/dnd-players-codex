package com.lyrismet.incadent.feature.session.presentation.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.lyrismet.incadent.core.format.displayDateRange
import com.lyrismet.incadent.core.format.joinWithDot
import com.lyrismet.incadent.core.format.toDisplayDate
import com.lyrismet.incadent.core.localization.currentAppLanguage
import com.lyrismet.incadent.feature.codex.domain.grouping.classWithLevel
import com.lyrismet.incadent.feature.codex.domain.model.PartyMember
import com.lyrismet.incadent.feature.combat.domain.model.Combat
import com.lyrismet.incadent.feature.combat.domain.results.shareTable
import com.lyrismet.incadent.feature.combat.presentation.summary.CombatCardItem
import com.lyrismet.incadent.feature.combat.presentation.summary.CombatPicture
import com.lyrismet.incadent.feature.mention.domain.MentionIndex
import com.lyrismet.incadent.feature.mention.domain.topMentions
import com.lyrismet.incadent.feature.mention.presentation.toChipItem
import com.lyrismet.incadent.feature.session.domain.model.SessionEntry
import com.lyrismet.incadent.feature.session.domain.model.SessionNote
import com.lyrismet.incadent.feature.session.domain.sessionDays
import com.lyrismet.incadent.feature.session.presentation.text.SessionPicture
import incadent.shared.generated.resources.Res
import incadent.shared.generated.resources.class_level_template
import incadent.shared.generated.resources.share_image_days
import incadent.shared.generated.resources.share_image_notes
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val MAX_MENTIONS = 6

/** the picture of the session, its days are counted the way the feed splits them */
@Composable
internal fun sessionPicture(
    note: SessionNote,
    overline: String,
    title: String,
    entries: List<SessionEntry>,
    cards: List<CombatCardItem>,
    index: MentionIndex,
): SessionPicture {
    val days = sessionDays(note.sessionDate.date, entries.map { it.createdAt.date } + cards.map { it.finishedAt.date })
    val mentions =
        remember(entries, index) { topMentions(entries.map { it.body }, index, MAX_MENTIONS).map { it.toChipItem() } }
    return SessionPicture(
        overline = overline,
        title = title,
        dates =
            joinWithDot(
                displayDateRange(days.first(), days.last(), currentAppLanguage()),
                pluralStringResource(Res.plurals.share_image_days, days.size, days.size),
                pluralStringResource(Res.plurals.share_image_notes, entries.size, entries.size),
            ),
        mentions = mentions,
        fights = cards.sortedBy { it.finishedAt },
    )
}

/** the picture of a fight, a class comes from the codex as it is now */
@Composable
internal fun combatPicture(
    combat: Combat,
    card: CombatCardItem,
    campaign: String,
    session: String,
    parties: List<PartyMember>,
): CombatPicture {
    val levelTemplate = stringResource(Res.string.class_level_template)
    val table =
        remember(combat, parties, levelTemplate) {
            val classes = parties.associate { it.id to it.classWithLevel(levelTemplate) }
            shareTable(combat) { classes[it.partyMemberId] ?: it.role }
        }
    return CombatPicture(
        card = card,
        place = joinWithDot(campaign, session, card.finishedAt.toDisplayDate(currentAppLanguage())),
        table = table,
    )
}
