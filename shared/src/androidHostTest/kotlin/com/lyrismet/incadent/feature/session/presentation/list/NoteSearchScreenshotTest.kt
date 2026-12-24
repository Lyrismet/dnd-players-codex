package com.lyrismet.incadent.feature.session.presentation.list

import com.github.takahirom.roborazzi.captureRoboImage
import com.lyrismet.incadent.core.designsystem.AppTheme
import com.lyrismet.incadent.feature.codex.domain.model.NpcLifeState
import com.lyrismet.incadent.feature.codex.domain.model.NpcStatus
import com.lyrismet.incadent.feature.mention.domain.MentionEntity
import com.lyrismet.incadent.feature.mention.domain.MentionSegment
import com.lyrismet.incadent.feature.session.domain.NoteQuery
import com.lyrismet.incadent.testing.WithEmbeddedScreens
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test

private fun npc(name: String) =
    MentionSegment.Mention(MentionEntity.NpcMention(1, name, NpcStatus.FRIEND, NpcLifeState.ALIVE))

private fun text(value: String) = MentionSegment.Text(value)

// the field over the diary, the found notes by session and day with the match marked, and the empty answer
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ru-w411dp-h891dp-xhdpi")
class NoteSearchScreenshotTest {
    private val sessions =
        listOf(
            SessionListItem(2, "II", 2, "Трактир «Старый брод»", "5 декабря 2026", 12, 7),
            SessionListItem(1, "I", 1, "Ворота Бродмура", "28 ноября 2026", 8, 5),
        )

    private fun capture(
        name: String,
        search: NoteSearchState,
    ) {
        captureRoboImage("session/$name.png") {
            WithEmbeddedScreens {
                AppTheme {
                    SessionListUi(
                        SessionListState(
                            campaignName = "Тени над Бродом",
                            sessions = sessions,
                            isLoading = false,
                            noteSearch = search,
                        ),
                    )
                }
            }
        }
    }

    private fun results(
        query: String,
        vararg days: FoundDayItem,
    ) = NoteSearchState(
        available = true,
        query = query,
        results = NoteSearchResults(query, NoteQuery(query), days.toList()),
    )

    @Test
    fun `the field stands over the sessions`() {
        capture("search_field", NoteSearchState(available = true))
    }

    @Test
    fun `found notes are grouped by session and day`() {
        capture(
            "search_found",
            results(
                "Гримм",
                FoundDayItem(
                    2,
                    "II",
                    "Трактир «Старый брод» у большой мельницы",
                    2,
                    listOf(
                        FoundNoteItem(
                            1,
                            "19:05",
                            listOf(
                                text("…ночью"),
                                npc("Гримм"),
                                text("сказал, что"),
                                npc("Сестра Ильва"),
                                text("ушла…"),
                            ),
                        ),
                    ),
                ),
                FoundDayItem(
                    1,
                    "I",
                    "Ворота Бродмура",
                    1,
                    listOf(
                        FoundNoteItem(2, "18:10", listOf(text("У ворот встретили стражника"), npc("Гримм"))),
                        FoundNoteItem(3, "18:40", listOf(text("Гримма ждут, гримм обещал 20 золотых."))),
                    ),
                ),
            ),
        )
    }

    @Test
    fun `nothing found offers to clear the search`() {
        capture("search_empty", results("дракон"))
    }
}
