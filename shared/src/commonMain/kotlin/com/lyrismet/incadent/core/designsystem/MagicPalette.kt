package com.lyrismet.incadent.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.lyrismet.incadent.core.preferences.MagicColor

/** the shades of one magic colour - what [AppPalette.Arcane] and its siblings read */
@Immutable
data class MagicPalette(
    val main: Color,
    val light: Color,
    val cell: Color,
    val cellOff: Color,
    val cellBorder: Color,
)

private val ArcanaMagic =
    MagicPalette(Color(0xFFB9A2F2), Color(0xFFD9CCFF), Color(0xFFA98BF0), Color(0xFF221C30), Color(0xFF3E3358))

// the text shade is lighter than the cell so labels keep 4.5 contrast on the cards
private val RubyMagic =
    MagicPalette(Color(0xFFEC6D94), Color(0xFFF7B3C8), Color(0xFFD7356A), Color(0xFF2A1219), Color(0xFF5A2236))
private val FrostMagic =
    MagicPalette(Color(0xFF8DBDF2), Color(0xFFCFE2FA), Color(0xFF7FB2F0), Color(0xFF141D2A), Color(0xFF2B3F5A))
private val GoldMagic =
    MagicPalette(
        AppPalette.StateGold,
        Color(0xFFF0DC8A),
        AppPalette.StateGoldBright,
        Color(0xFF211D0F),
        Color(0xFF4A3F1C),
    )
private val SilverMagic =
    MagicPalette(Color(0xFFB4BCCB), Color(0xFFDDE2EA), Color(0xFFB4BCCB), Color(0xFF1C1D1F), Color(0xFF3F4247))

val MagicColor.palette: MagicPalette
    get() =
        when (this) {
            MagicColor.ARCANA -> ArcanaMagic
            MagicColor.RUBY -> RubyMagic
            MagicColor.FROST -> FrostMagic
            MagicColor.GOLD -> GoldMagic
            MagicColor.SILVER -> SilverMagic
        }

// static for the same reason as the accent, a change is rare and recomposes the tree once
val LocalAppMagic = staticCompositionLocalOf { ArcanaMagic }
