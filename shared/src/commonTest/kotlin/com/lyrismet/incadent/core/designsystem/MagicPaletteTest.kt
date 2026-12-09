package com.lyrismet.incadent.core.designsystem

import androidx.compose.ui.graphics.Color
import com.lyrismet.incadent.core.preferences.MagicColor
import kotlin.test.Test
import kotlin.test.assertEquals

class MagicPaletteTest {
    // the default must keep the 0.9.2 violet for every player who never opens the setting
    @Test
    fun `arcana keeps the violet of the previous version`() {
        assertEquals(
            MagicPalette(
                Color(0xFFB9A2F2),
                Color(0xFFD9CCFF),
                Color(0xFFA98BF0),
                Color(0xFF221C30),
                Color(0xFF3E3358),
            ),
            MagicColor.ARCANA.palette,
        )
    }
}
