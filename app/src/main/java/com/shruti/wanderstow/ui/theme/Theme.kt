package com.shruti.wanderstow.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = ForestPine,
    onPrimary = Parchment,
    primaryContainer = Color(0xFFD4E8DC),
    onPrimaryContainer = ForestPine,
    inversePrimary = PineTint,
    secondary = Sage,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDE6DB),
    onSecondaryContainer = Color(0xFF273A2F),
    tertiary = TrailOrange,
    onTertiary = CampfireInk,
    tertiaryContainer = Color(0xFFFFDBC7),
    onTertiaryContainer = Color(0xFF4E240D),
    background = Parchment,
    onBackground = Charcoal,
    surface = Parchment,
    onSurface = Charcoal,
    surfaceVariant = Color(0xFFE3E4D9),
    onSurfaceVariant = Color(0xFF48574F),
    surfaceContainerLowest = Color(0xFFFFFCF4),
    surfaceContainerLow = Color(0xFFEFEBDD),
    surfaceContainer = Color(0xFFEAE6D9),
    surfaceContainerHigh = Color(0xFFE4E1D4),
    surfaceContainerHighest = Color(0xFFDEDBCF),
    surfaceDim = Color(0xFFDEDBCF),
    surfaceBright = Parchment,
    inverseSurface = PineShade,
    inverseOnSurface = Parchment,
    outline = Color(0xFF69766D),
    outlineVariant = Color(0xFFBBC4B8),
)

private val DarkColorScheme = darkColorScheme(
    primary = PineTint,
    onPrimary = ForestPine,
    primaryContainer = ForestPine,
    onPrimaryContainer = Color(0xFFD4E8DC),
    inversePrimary = ForestPine,
    secondary = SageTint,
    onSecondary = Color(0xFF273A2F),
    secondaryContainer = Color(0xFF394C40),
    onSecondaryContainer = Color(0xFFDDE6DB),
    tertiary = TrailOrange,
    onTertiary = CampfireInk,
    tertiaryContainer = Color(0xFF623317),
    onTertiaryContainer = Color(0xFFFFDBC7),
    background = PineShade,
    onBackground = Parchment,
    surface = PineShade,
    onSurface = Parchment,
    surfaceVariant = Color(0xFF31433A),
    onSurfaceVariant = Color(0xFFC3D0C6),
    surfaceContainerLowest = Color(0xFF0E1D18),
    surfaceContainerLow = Color(0xFF162A23),
    surfaceContainer = Color(0xFF1B3028),
    surfaceContainerHigh = Color(0xFF23382F),
    surfaceContainerHighest = Color(0xFF2B4137),
    surfaceDim = PineShade,
    surfaceBright = Color(0xFF344A40),
    inverseSurface = Parchment,
    inverseOnSurface = Charcoal,
    outline = Color(0xFF96A69A),
    outlineVariant = Color(0xFF495A50),
)

@Composable
fun WanderStowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = WanderStowTypography,
        content = content,
    )
}
