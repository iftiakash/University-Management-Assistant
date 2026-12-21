package com.qubartech.campusly.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary              = Color(0xFF9CCAFF),       // inverse primary
    onPrimary            = Color(0xFF003258),
    primaryContainer     = Color(0xFF004A7C),
    onPrimaryContainer   = Color(0xFFD0E4FF),
    secondary            = Color(0xFFB4C9DD),
    onSecondary          = Color(0xFF1E3344),
    secondaryContainer   = Color(0xFF354959),
    onSecondaryContainer = Color(0xFFD0E5F9),
    tertiary             = Color(0xFF76D6D5),
    onTertiary           = Color(0xFF003737),
    tertiaryContainer    = Color(0xFF005050),
    onTertiaryContainer  = Color(0xFF93F2F2),
    background           = DarkBase,
    onBackground         = DarkText,
    surface              = DarkSurface,
    onSurface            = DarkText,
    surfaceContainerLowest  = DarkBase,
    surfaceContainerLow     = DarkSurface,
    surfaceContainer        = DarkSurfaceSoft,
    surfaceContainerHigh    = DarkSurfaceHigh,
    surfaceVariant          = DarkSurfaceSoft,
    onSurfaceVariant        = DarkTextMuted,
    outline                 = Color(0xFF3D4F6B),
    outlineVariant          = Color(0xFF293348),
    error                   = ErrorRed,
    onError                 = OnErrorRed,
    errorContainer          = ErrorRedContainer,
    onErrorContainer        = OnErrorRedContainer
)

private val LightColorScheme = lightColorScheme(
    primary              = StitchPrimary,
    onPrimary            = StitchOnPrimary,
    primaryContainer     = StitchPrimaryContainer,
    onPrimaryContainer   = StitchOnPrimaryContainer,
    secondary            = StitchSecondary,
    onSecondary          = StitchOnSecondary,
    secondaryContainer   = StitchSecondaryContainer,
    onSecondaryContainer = StitchOnSecondaryContainer,
    tertiary             = StitchTertiary,
    onTertiary           = StitchOnTertiary,
    tertiaryContainer    = StitchTertiaryContainer,
    onTertiaryContainer  = StitchOnTertiaryContainer,
    background           = StitchBackground,
    onBackground         = StitchOnSurface,
    surface              = StitchSurface,
    onSurface            = StitchOnSurface,
    surfaceContainerLowest  = StitchSurfaceContainerLowest,
    surfaceContainerLow     = StitchSurfaceContainerLow,
    surfaceContainer        = StitchSurfaceContainerLow,
    surfaceContainerHigh    = StitchSurfaceContainerHigh,
    surfaceVariant          = StitchSurfaceContainerHigh,
    onSurfaceVariant        = StitchOnSurfaceVariant,
    outline                 = StitchOutline,
    outlineVariant          = StitchOutlineVariant,
    error                   = ErrorRed,
    onError                 = OnErrorRed,
    errorContainer          = ErrorRedContainer,
    onErrorContainer        = OnErrorRedContainer
)

@Composable
fun CampuslyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = Shapes,
        content = content
    )
}

