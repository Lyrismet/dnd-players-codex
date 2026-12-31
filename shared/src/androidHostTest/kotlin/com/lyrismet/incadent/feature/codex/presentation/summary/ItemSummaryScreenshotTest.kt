package com.lyrismet.incadent.feature.codex.presentation.summary

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppTheme
import com.lyrismet.incadent.core.designsystem.component.PortraitMark
import com.lyrismet.incadent.core.designsystem.component.icons.entity.EntityIcons
import com.lyrismet.incadent.domain.model.EntityKind
import com.lyrismet.incadent.feature.codex.domain.grouping.ItemOwnerView
import com.lyrismet.incadent.feature.codex.domain.model.Coin
import com.lyrismet.incadent.feature.codex.presentation.style.ItemMentionColor
import com.lyrismet.incadent.feature.mention.presentation.MentionChipItem
import com.lyrismet.incadent.feature.mention.presentation.MentionGlyph
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test

// the values of an item card stay on one line beside their labels
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ru-w411dp-h891dp-xhdpi")
class ItemSummaryScreenshotTest {
    private val item =
        EntitySummaryItem.ItemSummary(
            ref = EntityRef.Item(1),
            name = "Ключ со странным гербом",
            quantity = 1,
            price = 50,
            coin = Coin.GOLD,
            owner = ItemOwnerView.SHARED,
            ownerChip = null,
            notes = "Был у вожака гоблинов",
            emblem =
                EntityEmblem(PortraitMark.Icon(EntityIcons.Item), EntityEmblemShape.ROUNDED, ItemMentionColor),
            relatedNotes = emptyList(),
        )

    private fun capture(
        name: String,
        item: EntitySummaryItem.ItemSummary,
    ) = captureRoboImage("codex/$name.png") {
        AppTheme {
            Column(
                Modifier.background(AppPalette.Surface).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ItemSummaryBody(
                    item,
                    EntitySummarySheetActions({}, { _, _ -> }, { _, _ -> }, { _, _ -> }, { _, _ -> }),
                )
            }
        }
    }

    @Test
    fun `a card opened from a mention shows its facts`() = capture("item_card", item)

    @Test
    fun `a long owner name leaves the label whole`() {
        val name = "Архимаг Бартоломей Серебряный Лист из Северного Предела"
        val chip = MentionChipItem("1", MentionGlyph.Entity(EntityKind.NPC), name, ItemMentionColor)
        capture("item_card_long_owner", item.copy(owner = ItemOwnerView(EntityKind.NPC, name), ownerChip = chip))
    }
}
