package com.lyrismet.incadent.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.lyrismet.incadent.core.preferences.AccentColor

/** the shades of one accent - what [AppPalette.Gold] and its siblings read */
@Immutable
data class AccentPalette(
    val main: Color,
    val bright: Color,
    val dim: Color,
    val cellOff: Color,
    val cellBorder: Color,
)

private val GoldAccent =
    AccentPalette(
        AppPalette.StateGold,
        AppPalette.StateGoldBright,
        Color(0xFFB8993A),
        Color(0xFF211D0F),
        Color(0xFF4A3F1C),
    )
private val SilverAccent =
    AccentPalette(Color(0xFFB4BCCB), Color(0xFFCAD0DB), Color(0xFF9DA4B1), Color(0xFF1C1D1F), Color(0xFF3F4247))
private val AmethystAccent =
    AccentPalette(Color(0xFFA587E0), Color(0xFFBCA2EE), Color(0xFF997ED0), Color(0xFF1A1523), Color(0xFF3A2F4E))
private val TurquoiseAccent =
    AccentPalette(Color(0xFF3FBFC4), Color(0xFF79D2D6), Color(0xFF37A6AB), Color(0xFF0A1E1E), Color(0xFF164345))

val AccentColor.palette: AccentPalette
    get() =
        when (this) {
            AccentColor.GOLD -> GoldAccent
            AccentColor.SILVER -> SilverAccent
            AccentColor.AMETHYST -> AmethystAccent
            AccentColor.TURQUOISE -> TurquoiseAccent
        }

// static - the accent changes rarely and every screen reads it, so a change recomposes the whole tree once
val LocalAppAccent = staticCompositionLocalOf { GoldAccent }
