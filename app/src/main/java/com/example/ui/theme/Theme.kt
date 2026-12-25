package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val JituLightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = OnEmeraldPrimaryContainer,
    secondary = BurnishedGold,
    onSecondary = Color.White,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = OnGoldContainer,
    tertiary = SlateTertiary,
    onTertiary = Color.White,
    tertiaryContainer = SlateContainer,
    onTertiaryContainer = OnSlateContainer,
    background = AlabasterCanvas,
    onBackground = ObsidianInk,
    surface = AlabasterCanvas,
    onSurface = ObsidianInk,
    surfaceVariant = ParchmentSurface,
    onSurfaceVariant = StoneMuted,
    surfaceContainerLowest = WarmWhiteCard,
    surfaceContainerLow = Color(0xFFF7F4EE),
    surfaceContainer = ParchmentSurface,
    surfaceContainerHigh = Color(0xFFEEE9DF),
    surfaceContainerHighest = Color(0xFFE5DFD3),
    outline = StoneOutline,
    outlineVariant = StoneOutlineVariant,
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorContainer,
    onErrorContainer = Color(0xFF410002),
)

private val JituDarkColorScheme = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = OnDarkEmeraldPrimary,
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = OnDarkEmeraldContainer,
    secondary = DarkGoldSecondary,
    onSecondary = OnDarkGoldSecondary,
    secondaryContainer = DarkGoldContainer,
    onSecondaryContainer = OnDarkGoldContainer,
    tertiary = Color(0xFF9AC5E0),
    onTertiary = Color(0xFF00344C),
    tertiaryContainer = Color(0xFF174966),
    onTertiaryContainer = Color(0xFFCDE6F8),
    background = DarkObsidianCanvas,
    onBackground = DarkCreamInk,
    surface = DarkObsidianCanvas,
    onSurface = DarkCreamInk,
    surfaceVariant = DarkCharcoalSurface,
    onSurfaceVariant = DarkMutedInk,
    surfaceContainerLowest = Color(0xFF0A0E0C),
    surfaceContainerLow = DarkCharcoalSurface,
    surfaceContainer = DarkElevatedCard,
    surfaceContainerHigh = Color(0xFF25302B),
    surfaceContainerHighest = Color(0xFF2E3B35),
    outline = DarkStoneOutline,
    outlineVariant = DarkStoneOutlineVariant,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

val JituShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun JituDigitalTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) JituDarkColorScheme else JituLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = JituShapes,
        content = content,
    )
}
