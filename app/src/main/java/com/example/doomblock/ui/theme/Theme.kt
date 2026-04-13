package com.example.doomblock.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DoomDarkColorScheme = darkColorScheme(
    primary            = IndigoPrimary,
    onPrimary          = OnPrimary,
    primaryContainer   = IndigoContainer,
    onPrimaryContainer = IndigoLight,

    secondary            = SkyBlue,
    onSecondary          = SpaceBlack,
    secondaryContainer   = SkyContainer,
    onSecondaryContainer = SkyBlue,

    tertiary            = EmeraldGreen,
    onTertiary          = SpaceBlack,
    tertiaryContainer   = Color(0xFF1A3028),
    onTertiaryContainer = EmeraldGreen,

    error            = CoralRed,
    onError          = OnPrimary,
    errorContainer   = CoralContainer,
    onErrorContainer = CoralRed,

    background        = SpaceBlack,
    onBackground      = OnDark,

    surface           = NavyDeep,
    onSurface         = OnDark,
    surfaceVariant    = NavyVariant,
    onSurfaceVariant  = OnDarkVariant,

    outline           = NavyVariant,
    outlineVariant    = Color(0xFF252B42),

    inverseSurface    = OnDark,
    inverseOnSurface  = NavyDeep,
    inversePrimary    = IndigoContainer,

    surfaceContainer        = NavySurface,
    surfaceContainerHigh    = NavyVariant,
    surfaceContainerHighest = Color(0xFF222840),
    surfaceContainerLow     = NavyDeep,
    surfaceContainerLowest  = SpaceBlack,
    surfaceDim              = SpaceBlack,
    surfaceBright           = NavyVariant,
)

@Composable
fun DoomBlockTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DoomDarkColorScheme,
        typography  = Typography,
        content     = content
    )
}
