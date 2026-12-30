package com.lyrismet.incadent.feature.session.presentation.detail

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.lyrismet.incadent.core.designsystem.AppTheme
import com.lyrismet.incadent.feature.codex.domain.model.NpcLifeState
import com.lyrismet.incadent.feature.codex.domain.model.NpcStatus
import com.lyrismet.incadent.feature.combat.domain.model.CombatOutcome
import com.lyrismet.incadent.feature.combat.domain.model.CombatSide
import com.lyrismet.incadent.feature.combat.domain.results.Highlights
import com.lyrismet.incadent.feature.combat.domain.results.ShareRow
import com.lyrismet.incadent.feature.combat.domain.results.ShareTable
import com.lyrismet.incadent.feature.combat.domain.results.fightDuration
import com.lyrismet.incadent.feature.combat.presentation.summary.CombatCardItem
import com.lyrismet.incadent.feature.combat.presentation.summary.CombatPicture
import com.lyrismet.incadent.feature.combat.presentation.summary.CombatPictureFrame
import com.lyrismet.incadent.feature.combat.presentation.summary.CombatSummary
import com.lyrismet.incadent.feature.mention.domain.MentionEntity
import com.lyrismet.incadent.feature.mention.presentation.toChipItem
import com.lyrismet.incadent.feature.session.presentation.text.SessionPicture
import com.lyrismet.incadent.feature.session.presentation.text.SessionPictureFrame
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test

private const val PLACE = "Морской дракон · Сессия XII · 28 ноября 2026"
private val ChatSize = DpSize(400.dp, 720.dp)

private fun card(
    title: String,
    rounds: Int,
    top: Pair<String, Int>? = "Торвальд" to 31,
    outcome: CombatOutcome = CombatOutcome.VICTORY,
) = CombatCardItem(
    id = rounds.toLong(),
    finishedAt = evening,
    timeLabel = "20:30",
    rounds = rounds,
    duration = fightDuration(rounds),
    title = title,
    outcome = outcome,
    summary = CombatSummary(emptyList(), Highlights(top, emptyList(), emptyList()), emptyList()),
)

private fun hero(
    name: String,
    subtitle: String,
    dealt: Int,
    taken: Int,
    healed: Int = 0,
) = ShareRow(name, subtitle, CombatSide.PARTY, dealt, taken, healed, defeated = false)

private fun foe(
    name: String,
    dealt: Int,
    taken: Int,
    defeated: Boolean = true,
) = ShareRow(name, "", CombatSide.ENEMY, dealt, taken, 0, defeated)

// the pictures at the size a chat shows them, the sheet around them opens in its own window the capture does not see
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ru-w411dp-h891dp-xhdpi")
class SharePictureScreenshotTest {
    private fun capture(
        name: String,
        picture: @Composable (GraphicsLayer) -> Unit,
    ) = captureRoboImage("session/share_$name.png") { AppTheme { picture(rememberGraphicsLayer()) } }

    private fun fight(
        name: String,
        card: CombatCardItem,
        table: ShareTable,
    ) = capture(
        name,
    ) { CombatPictureFrame(CombatPicture(card, PLACE, table), it, maxSize = ChatSize) }

    @Test
    fun `a fight of six`() {
        val rows =
            listOf(
                hero("Мира", "Колдунья 7 ур.", 18, 9),
                hero("Торвальд", "Жрец 7 ур.", 31, 7, 12),
                hero("Брек", "", 14, 0),
                hero("Сэлвин", "Следопыт 6 ур.", 22, 0),
                foe("Пиратский капитан", 9, 58),
                foe("Пират I", 7, 16),
            )
        fight("fight", card("Пиратский капитан", 4), ShareTable(rows, compact = false))
    }

    @Test
    fun `a short fight with long names`() {
        val rows =
            listOf(
                hero("Аэлинатриэль Звездопадная из Дома Серебряных Ив", "Волшебница 7 ур.", 24, 6),
                foe("Верховный жрец Культа Багрового Прилива", 11, 47, defeated = false),
            )
        val title = "Верховный жрец Культа Багрового Прилива, Хранитель затонувшего храма и его верная стража из глубин"
        fight(
            "fight_long",
            card(title, 12, top = null, outcome = CombatOutcome.RETREAT),
            ShareTable(rows, compact = false),
        )
    }

    @Test
    fun `eight participants with classes all stay`() {
        val rows =
            List(5) { hero("Герой $it", "Волшебница 7 ур.", 10 + it, it, it) } + List(3) { foe("Враг $it", it, 16) }
        fight("fight_eight", card("Верховный жрец Культа Багрового Прилива", 4), ShareTable(rows, compact = false))
    }

    @Test
    fun `a big fight is taller and tighter`() {
        val rows =
            List(7) { hero("Герой $it", "", 10 + it, it, it) } +
                listOf(foe("Капитан Скарр", 9, 58), foe("Пират ×6", 21, 96), foe("Акула ×3", 12, 41, defeated = false))
        fight("fight_big", card("Абордаж", 7), ShareTable(rows, compact = true))
    }

    @Test
    fun `rows that do not fit give way to how many are left`() {
        val rows = List(30) { foe("Враг $it", it, it * 2) }
        fight("fight_overflow", card("Осада", 9), ShareTable(rows, compact = true))
    }

    @Test
    fun `a session with mentions and fights`() {
        val mentions =
            listOf(
                MentionEntity.PartyMention(1, "Мира"),
                MentionEntity.PartyMention(2, "Торвальд"),
                MentionEntity.LocationMention(1, "Мыс Кракена"),
                MentionEntity.NpcMention(1, "Капитан Скарр", NpcStatus.NEUTRAL, NpcLifeState.ALIVE),
                MentionEntity.NpcMention(2, "Пиратский капитан", NpcStatus.ENEMY, NpcLifeState.DEAD),
            )
        session(
            "session",
            mentions,
            listOf(card("Пиратский капитан", 4), card("Акулы у рифа", 2, "Сэлвин" to 14, CombatOutcome.RETREAT)),
        )
    }

    @Test
    fun `a session without mentions and fights has no empty blocks`() =
        session("session_plain", emptyList(), emptyList())

    private fun session(
        name: String,
        mentions: List<MentionEntity>,
        fights: List<CombatCardItem>,
    ) = capture(name) { layer ->
        SessionPictureFrame(
            SessionPicture(
                "Сессия XII · Морской дракон",
                "Буря у мыса Кракена",
                "28–29 ноября 2026 · 2 дня · 14 заметок",
                mentions.map { it.toChipItem() },
                fights,
            ),
            layer,
            maxSize = ChatSize,
        )
    }

    @Test
    fun `the card of a fight has the share button beside delete`() = feed("session/share_card.png", readOnly = false)

    @Test
    fun `an archived card keeps only the share button`() = feed("session/share_card_archive.png", readOnly = true)

    private fun feed(
        path: String,
        readOnly: Boolean,
    ) = captureRoboImage(path) {
        val items = listOf(SessionFeedItem.Combat(card("Пиратский капитан", 4)))
        AppTheme {
            SessionDetailUi(
                SessionDetailState(
                    isLoading = false,
                    readOnly = readOnly,
                    feed = SessionFeedState(items, readOnly = readOnly),
                ),
            )
        }
    }
}
