package com.lyrismet.incadent.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import com.lyrismet.incadent.core.preferences.AccentColor
import com.lyrismet.incadent.core.preferences.MagicColor

// Dark Fantasy Codex is dark-only by design - no light color scheme
private fun appDarkColorScheme(accent: AccentPalette) =
    darkColorScheme(
        primary = accent.main,
        onPrimary = AppPalette.Background,
        secondary = AppPalette.Emerald,
        onSecondary = AppPalette.Background,
        tertiary = AppPalette.Azure,
        onTertiary = AppPalette.Background,
        error = AppPalette.Maroon,
        onError = AppPalette.TextPrimary,
        background = AppPalette.Background,
        onBackground = AppPalette.TextPrimary,
        surface = AppPalette.Surface,
        onSurface = AppPalette.TextPrimary,
        surfaceVariant = AppPalette.SurfaceVariant,
        onSurfaceVariant = AppPalette.TextSecondary,
        outline = AppPalette.Border,
        outlineVariant = AppPalette.BorderSubtle,
    )

@Composable
fun AppTheme(
    accent: AccentColor = AccentColor.GOLD,
    magic: MagicColor = MagicColor.ARCANA,
    content: @Composable () -> Unit,
) {
    val palette = accent.palette
    CompositionLocalProvider(LocalAppAccent provides palette, LocalAppMagic provides magic.palette) {
        MaterialTheme(
            colorScheme = remember(palette) { appDarkColorScheme(palette) },
            typography = appTypography(),
            content = content,
        )
    }
}

/** the accent of [AppTheme] swapped for [accent] inside [content] - the preview of a not yet applied choice */
@Composable
fun AccentPreview(
    accent: AccentColor,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalAppAccent provides accent.palette, content = content)
}

/** the magic colour of [AppTheme] swapped for [magic] inside [content] - the preview of a not yet applied choice */
@Composable
fun MagicPreview(
    magic: MagicColor,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalAppMagic provides magic.palette, content = content)
}
